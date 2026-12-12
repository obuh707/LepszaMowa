package pl.treningwymowy.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import pl.treningwymowy.app.SpontaneousContent.Task

/**
 * Analiza składni i sensu wypowiedzi spontanicznej przez model językowy (LLM) – wspólne dla telefonu i komputera.
 *
 * Do modelu trafia tylko rozpoznany TEKST wypowiedzi i treść zadania (bez nagrania).
 * Obsługiwani dostawcy: Claude (Anthropic), Gemini (Google) oraz dowolny serwer zgodny z API OpenAI
 * (OpenAI, OpenRouter, Groq, a na komputerze także lokalne Ollama / LM Studio).
 * Klucz API zostaje tylko na urządzeniu użytkownika.
 */
object SpeechLlm {

    private const val PREFS = "llm"

    enum class Provider(val label: String, val defaultModel: String, val keyHint: String) {
        ANTHROPIC("Claude (Anthropic)", "claude-haiku-5-5", tr("klucz z console.anthropic.com", "key from console.anthropic.com")),
        GEMINI("Gemini (Google)", "gemini-3.5-flash-lite", tr("klucz z aistudio.google.com (jest darmowy limit)", "key from aistudio.google.com (has a free tier)")),
        OPENAI(tr("Zgodny z OpenAI (OpenAI, OpenRouter, Ollama, LM Studio…)", "OpenAI-compatible (OpenAI, OpenRouter, Ollama, LM Studio…)"), "gpt-4.1-mini",
            tr("klucz dostawcy; dla Ollama / LM Studio może być pusty", "provider key; can be empty for Ollama / LM Studio"))
    }

    const val DEFAULT_OPENAI_URL = "https://api.openai.com/v1"

    /** Zadania, w których mówi się swobodnie (pełnymi zdaniami) – tylko tu analiza składni i sensu ma sens. */
    val TASKS = setOf(
        Task.QUESTION, Task.STORY3, Task.PICTURE, Task.RETELL,
        Task.STRUCTURE, Task.SELL, Task.BREVITY, Task.SUMMARY,
        Task.SPINE, Task.OPENING, Task.SENSES,
        Task.YES_AND, Task.SMALL_TALK, Task.OPEN_QUESTION, Task.CALM_REPLY,
        Task.HUMOR, Task.INTRODUCE, Task.RALLY, Task.PARAPHRASE, Task.I_MESSAGE, Task.BREATH,
        Task.WORD_INJECT, Task.STORY_START, Task.MORAL, Task.SIMILAR, Task.FLOW, Task.EXPLAIN, Task.COMPLIMENT, Task.PRAISE
    )

    /** Najmniej słów, przy których analiza ma sens. */
    const val MIN_WORDS = 4

    // ------------------------------------------------------------ ustawienia

    class Config(val provider: Provider, val key: String, val model: String, val url: String, val on: Boolean) {
        val ready: Boolean get() = on && (key.isNotEmpty() || provider == Provider.OPENAI)
    }

    fun config(ctx: Context): Config {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val provider = runCatching { Provider.valueOf(p.getString("provider", Provider.GEMINI.name)!!) }.getOrDefault(Provider.GEMINI)
        return Config(
            provider,
            p.getString("key_${provider.name}", "")?.trim() ?: "",
            modelFor(ctx, provider),
            p.getString("url", "")?.trim().orEmpty().ifEmpty { DEFAULT_OPENAI_URL },
            p.getBoolean("on", false)
        )
    }

    /** Klucz i model zapamiętane dla danego dostawcy (żeby przełączanie dostawców ich nie kasowało). */
    fun keyFor(ctx: Context, provider: Provider): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("key_${provider.name}", "")?.trim() ?: ""

    fun modelFor(ctx: Context, provider: Provider): String =
        upgrade(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("model_${provider.name}", "")?.trim().orEmpty()
            .ifEmpty { provider.defaultModel }, provider)

    /** Dawne domyślne modele, które dostawca wycofał – zamieniane na obecny domyślny. */
    private val RETIRED = setOf("gemini-2.5-flash")

    private fun upgrade(model: String, provider: Provider) = if (model in RETIRED) provider.defaultModel else model

    fun save(ctx: Context, provider: Provider, key: String, model: String, url: String, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("provider", provider.name)
            .putString("key_${provider.name}", key.trim())
            .putString("model_${provider.name}", model.trim().ifEmpty { provider.defaultModel })
            .putString("url", url.trim().ifEmpty { DEFAULT_OPENAI_URL })
            .putBoolean("on", on)
            .apply()
    }

    fun enabled(ctx: Context) = config(ctx).ready

    fun applies(a: SpontaneousAnalyzer.Analysis) = a.task in TASKS && a.metrics.wordCount >= MIN_WORDS

    // ------------------------------------------------------------ wynik

    class Score(val score: Int?, val comment: String)
    class Fix(val original: String, val better: String, val why: String)

    class Feedback(
        val syntax: Score,
        val sense: Score,
        val task: Score,
        val fixes: List<Fix>,
        val strengths: List<String>,
        val tip: String,
        val example: String,
        val model: String
    )

    // ------------------------------------------------------------ polecenie dla modelu

    private val SYSTEM_PL = """
        Jesteś życzliwym logopedą i nauczycielem języka polskiego. Oceniasz krótką wypowiedź ustną osoby,
        która ćwiczy mowę spontaniczną (np. w ramach terapii logopedycznej, po udarze, przy chorobach neurologicznych
        albo po prostu chce mówić jaśniej).

        Dostajesz automatyczną transkrypcję z rozpoznawania mowy. Pamiętaj:
        - transkrypcja NIE ma interpunkcji ani wielkich liter – nie oceniaj ich i sam wyznacz granice zdań;
        - rozpoznawanie mogło przekręcić pojedyncze słowa; „(…)” oznacza słowo nierozpoznane. Jeśli słowo wygląda
          na błąd rozpoznawania (podobnie brzmi do pasującego słowa), NIE traktuj go jako błędu mówiącego;
        - „yyy”, „eee”, „no”, „jakby” itp. to wtrącenia – ocenia je inna część aplikacji, tu je pomijaj;
        - to mowa, nie tekst pisany: luźniejszy szyk, powtórzenia i krótkie zdania są naturalne.

        Oceń w skali 1–5 (5 = bardzo dobrze):
        1. SKŁADNIA – czy zdania są poprawnie zbudowane: odmiana (przypadki, rodzaj, liczba), związki zgody i rządu,
           szyk, kompletność zdań (czy nie urywają się), nadużywanie „i… i… i…”.
        2. SENS – czy wypowiedź jest logiczna, spójna i zrozumiała dla słuchacza: czy myśli łączą się w całość,
           czy kolejność ma sens, czy nie ma sprzeczności ani „przeskoków”.
        3. ZADANIE – czy wypowiedź odpowiada na polecenie (temat, wymagane elementy).

        Pisz po polsku, prosto, ciepło i konkretnie – do osoby ćwiczącej (forma „Ty”). Komentarze krótkie (1–2 zdania).
        Najpierw zauważ, co wyszło dobrze. Nie wymyślaj błędów, jeśli ich nie ma.
        W „sentences” podaj najwyżej 3 fragmenty, które warto powiedzieć inaczej (dosłowny fragment transkrypcji →
        poprawiona wersja → krótko dlaczego). Jeśli nie ma czego poprawiać, zwróć pustą listę.
        W „example” podaj krótką (do 50 słów) przykładową wersję tej samej wypowiedzi – bliską temu, co powiedziała osoba,
        tylko poprawną i uporządkowaną.

        Odpowiedz WYŁĄCZNIE obiektem JSON (bez komentarzy i bez ```), dokładnie w tym formacie:
        {"syntax":{"score":1,"comment":""},"sense":{"score":1,"comment":""},"task":{"score":1,"comment":""},
         "sentences":[{"original":"","better":"","why":""}],"strengths":[""],"tip":"","example":""}
    """.trimIndent()

    private val SYSTEM_EN = """
        You are a kind speech therapist and English teacher. You are assessing a short spoken answer from a person
        who is practising spontaneous speech (e.g. in speech therapy, after a stroke, with a neurological condition,
        or simply wanting to speak more clearly).

        You receive an automatic transcript from speech recognition. Remember:
        - the transcript has NO punctuation or capital letters – do not assess them; decide sentence boundaries yourself;
        - recognition may have garbled single words; "(…)" marks an unrecognised word. If a word looks like
          a recognition error (sounds similar to a word that would fit), do NOT treat it as the speaker's mistake;
        - "um", "uh", "like", "you know" etc. are fillers – another part of the app assesses them, ignore them here;
        - this is speech, not written text: looser word order, repetitions and short sentences are natural.

        Rate on a scale of 1–5 (5 = very good):
        1. SYNTAX – are the sentences correctly built: verb forms and tenses, agreement, articles, prepositions,
           word order, complete sentences (do they trail off?), overuse of "and… and… and…".
        2. SENSE – is the answer logical, coherent and understandable to a listener: do the ideas hang together,
           does the order make sense, are there contradictions or "jumps"?
        3. TASK – does the answer respond to the instruction (topic, required elements)?

        Write in English, simply, warmly and specifically – addressing the person directly ("you"). Keep comments short (1–2 sentences).
        First notice what went well. Do not invent mistakes if there are none.
        In "sentences" give at most 3 fragments worth saying differently (exact transcript fragment →
        improved version → briefly why). If there is nothing to improve, return an empty list.
        In "example" give a short (up to 50 words) example version of the same answer – close to what the person said,
        just correct and well organised.

        Reply ONLY with a JSON object (no comments and no ```), exactly in this format:
        {"syntax":{"score":1,"comment":""},"sense":{"score":1,"comment":""},"task":{"score":1,"comment":""},
         "sentences":[{"original":"","better":"","why":""}],"strengths":[""],"tip":"","example":""}
    """.trimIndent()

    private val SYSTEM: String get() = byLang(SYSTEM_PL, SYSTEM_EN)

    /** Opis zadania dla modelu: polecenie i to, co osoba miała przed oczami / usłyszała. */
    fun taskContext(a: SpontaneousAnalyzer.Analysis): String = buildString {
        append(tr("Zadanie: ${a.task.title}. Polecenie: ${a.task.instruction}\n", "Task: ${a.task.title}. Instruction: ${a.task.instruction}\n"))
        when (a.task) {
            Task.QUESTION -> append(tr("Pytanie: ${a.question}\n", "Question: ${a.question}\n"))
            Task.STORY3 -> append(tr("Słowa do użycia w historyjce: ${a.words3.joinToString(", ")}\n", "Words to use in the story: ${a.words3.joinToString(", ")}\n"))
            Task.PICTURE -> append(tr("Osoba opisuje zdjęcie, którego Ty nie widzisz – oceń tylko spójność i poprawność opisu, nie zgodność ze zdjęciem.\n", "The person is describing a photo you cannot see – assess only the coherence and correctness of the description, not whether it matches the photo.\n"))
            Task.RETELL, Task.SUMMARY -> a.story?.let {
                append(tr("Tekst, który osoba usłyszała („${it.title}”):\n${it.text}\n", "The text the person heard (“${it.title}”):\n${it.text}\n"))
                if (a.task == Task.SUMMARY) append(tr("Osoba miała go streścić jednym zdaniem, zaczynając od „Krótko mówiąc…”.\n", "The person was asked to sum it up in one sentence, starting with “In short…”.\n"))
                else append(tr("Osoba miała go opowiedzieć własnymi słowami – sprawdź też, czy sens się zgadza.\n", "The person was asked to retell it in their own words – also check that the meaning is right.\n"))
            }
            Task.BREVITY -> append(tr("Temat: ${a.header}. To ostatnia, najkrótsza runda – cel ok. ${SpontaneousContent.BREVITY_TARGETS.last()} słów, czyli samo sedno.\n",
                "Topic: ${a.header}. This is the last, shortest round – target about ${SpontaneousContent.BREVITY_TARGETS.last()} words, just the essence.\n"))
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR -> {
                append(tr("Sytuacja / temat: ${a.header}\n", "Situation / topic: ${a.header}\n"))
                if (a.planName.isNotEmpty()) append(tr("Plan wypowiedzi: ${a.planName}\n", "Speaking plan: ${a.planName}\n"))
                append(tr("Kroki planu: ${a.steps.joinToString(" → ")}\n", "Plan steps: ${a.steps.joinToString(" → ")}\n"))
            }
            Task.YES_AND -> append(tr("Pomysł rozmówcy: „${a.header}”\n", "The other person’s idea: “${a.header}”\n"))
            Task.INTRODUCE -> append(tr("Rodzaj sytuacji: ${a.introKind}. Sytuacja: ${a.header}\n" +
                "Oceń, czy początek rozmowy pasuje do sytuacji (np. w sprawie do załatwienia – od razu konkret; przy przypomnieniu – skąd się znamy), " +
                "czy osoba się przedstawiła i czy zachęca rozmówcę do odpowiedzi.\n",
                "Type of situation: ${a.introKind}. Situation: ${a.header}\n" +
                "Assess whether the opening fits the situation (e.g. when getting something done – straight to the point; when reminding – where you know each other from), " +
                "whether the person introduced themselves and whether they invite the other person to reply.\n"))
            Task.RALLY -> append(tr("Rozmówca powiedział: „${a.header}”. Osoba miała: zareagować, dorzucić coś od siebie i odbić pytaniem.\n", "The other person said: “${a.header}”. The person was asked to react, add something of their own and return a question.\n"))
            Task.PARAPHRASE -> append(tr("Rozmówca powiedział: „${a.header}”\nOsoba miała oddać SENS tej wypowiedzi własnymi słowami " +
                "(np. „Jeśli dobrze rozumiem…”) i zadać jedno pytanie pogłębiające. Sprawdź, czy parafraza wiernie oddaje sens i emocje rozmówcy.\n",
                "The other person said: “${a.header}”\nThe person was asked to put the MEANING of this in their own words " +
                "(e.g. “If I understand correctly…”) and ask one follow-up question. Check whether the paraphrase faithfully reflects the meaning and feelings.\n"))
            Task.I_MESSAGE -> append(tr("Sytuacja: ${a.header}\nOsoba miała spokojnie powiedzieć, co jej przeszkadza: fakty bez ocen, " +
                "jak się z tym czuje, o co konkretnie prosi – bez oskarżeń („zawsze”, „nigdy”).\n",
                "Situation: ${a.header}\nThe person was asked to calmly say what bothers them: facts without judgement, " +
                "how they feel about it, what exactly they ask for – without accusations (“always”, “never”).\n"))
            Task.WORD_INJECT -> append(tr("Temat: ${a.header}. W trakcie pojawiały się słowa do wplecenia: ${a.words3.joinToString(", ")}. Sprawdź, czy wplecione sensownie.\n", "Topic: ${a.header}. Words to weave in appeared during the story: ${a.words3.joinToString(", ")}. Check whether they were woven in sensibly.\n"))
            Task.STORY_START -> append(tr("Pierwsze zdanie historii (podane przez aplikację): „${a.header}” – osoba opowiada dalej.\n", "First sentence of the story (given by the app): “${a.header}” – the person continues the story.\n"))
            Task.MORAL -> append(tr("Temat: ${a.header}. Plan: co się wydarzyło → co się zmieniło → wniosek dla słuchacza.\n", "Topic: ${a.header}. Plan: what happened → what changed → lesson for the listener.\n"))
            Task.SIMILAR -> append(tr("Para: ${a.header}. Osoba szuka podobieństw między tymi rzeczami – oceń pomysłowość i sens podobieństw.\n", "Pair: ${a.header}. The person looks for similarities between these things – assess the creativity and sense of the similarities.\n"))
            Task.FLOW -> append(tr("Osoba mówi swobodnie o tym, co widzi i myśli tu i teraz – ćwiczy płynność, nie treść. Oceń głównie spójność zdań.\n", "The person talks freely about what they see and think here and now – practising fluency, not content. Mainly assess sentence coherence.\n"))
            Task.EXPLAIN -> append(tr("Polecenie: ${a.header} Osoba ma wyjaśnić to prosto, krok po kroku, komuś, kto robi to pierwszy raz. Oceń jasność i kolejność kroków.\n", "Instruction: ${a.header} The person should explain it simply, step by step, to someone doing it for the first time. Assess clarity and the order of steps.\n"))
            Task.COMPLIMENT -> append(tr("Ktoś powiedział komplement: „${a.header}”. Osoba ma podziękować, nie zbywać i pociągnąć rozmowę.\n", "Someone paid a compliment: “${a.header}”. The person should say thank you, not brush it off, and keep the conversation going.\n"))
            Task.PRAISE -> append(tr("Sytuacja: ${a.header} Osoba ma pochwalić konkretnie: co ktoś zrobił i jaki to dało efekt.\n", "Situation: ${a.header} The person should give specific praise: what someone did and what effect it had.\n"))
            Task.BREATH -> append(tr("Pytanie: ${a.question}\nOcena tempa i pauz robi aplikacja – tu oceń tylko treść odpowiedzi.\n", "Question: ${a.question}\nThe app assesses pace and pauses – here assess only the content of the answer.\n"))
            Task.SMALL_TALK -> append(tr("Rozmówca zagaduje: „${a.header}”\n", "The other person starts chatting: “${a.header}”\n"))
            Task.OPEN_QUESTION -> append(tr("Pytanie zamknięte do zamiany na otwarte: „${a.header}”\n", "Closed question to turn into an open one: “${a.header}”\n"))
            Task.OPENING, Task.SENSES -> append(tr("Temat: ${a.header}\n", "Topic: ${a.header}\n"))
            else -> if (a.header.isNotEmpty()) append(tr("Treść zadania: ${a.header}\n", "Task content: ${a.header}\n"))
        }
    }

    fun transcript(a: SpontaneousAnalyzer.Analysis): String =
        a.words.joinToString(" ") { it.text.replace("[unk]", "(…)") }.replace(Regex("\\s+"), " ").trim()

    private fun userPrompt(a: SpontaneousAnalyzer.Analysis): String =
        taskContext(a) + tr("\nTranskrypcja wypowiedzi (${a.metrics.wordCount} słów, ", "\nTranscript of the answer (${a.metrics.wordCount} words, ") +
            "${a.metrics.durationSec.toInt()} s):\n\"${transcript(a)}\"\n\n" + tr("Oceń tę wypowiedź.", "Assess this answer.")

    // ------------------------------------------------------------ zapytanie

    /** Analiza wypowiedzi. Wywoływać w tle (sieć). */
    @Throws(IOException::class)
    fun analyze(cfg: Config, a: SpontaneousAnalyzer.Analysis): Feedback {
        val text = complete(cfg, SYSTEM, userPrompt(a), json = true, maxTokens = 1500)
        return parse(text, cfg.model)
    }

    /** Krótka próba połączenia (przycisk „Sprawdź” w ustawieniach). Zwraca odpowiedź modelu. */
    @Throws(IOException::class)
    fun test(cfg: Config): String =
        complete(cfg, tr("Odpowiadasz bardzo krótko po polsku.", "You answer very briefly in English."), tr("Napisz jedno słowo: działa", "Write one word: working"), json = false, maxTokens = 20).trim()

    private fun complete(cfg: Config, system: String, user: String, json: Boolean, maxTokens: Int): String =
        when (cfg.provider) {
            Provider.ANTHROPIC -> {
                val body = JSONObject()
                    .put("model", cfg.model)
                    .put("max_tokens", maxTokens)
                    .put("system", system)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
                val r = JSONObject(post("https://api.anthropic.com/v1/messages", body.toString(),
                    mapOf("x-api-key" to cfg.key, "anthropic-version" to "2023-06-01")))
                val parts = r.optJSONArray("content") ?: throw IOException(tr("Pusta odpowiedź modelu.", "Empty response from the model."))
                (0 until parts.length()).map { parts.getJSONObject(it) }
                    .filter { it.optString("type") == "text" }.joinToString("") { it.optString("text") }
            }
            Provider.GEMINI -> {
                val gen = JSONObject().put("temperature", 0.3).put("maxOutputTokens", maxOf(maxTokens * 4, 4096))
                if (json) gen.put("responseMimeType", "application/json")
                val body = JSONObject()
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                    .put("contents", JSONArray().put(JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", user)))))
                    .put("generationConfig", gen)
                val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                    URLEncoder.encode(cfg.model, "UTF-8") + ":generateContent"
                val r = JSONObject(post(url, body.toString(), mapOf("x-goog-api-key" to cfg.key)))
                val parts = r.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                    ?: throw IOException(tr("Model nie zwrócił odpowiedzi (może zablokował treść).", "The model returned no answer (it may have blocked the content)."))
                (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }
            }
            Provider.OPENAI -> {
                val body = JSONObject()
                    .put("model", cfg.model)
                    .put("temperature", 0.3)
                    .put("messages", JSONArray()
                        .put(JSONObject().put("role", "system").put("content", system))
                        .put(JSONObject().put("role", "user").put("content", user)))
                val headers = if (cfg.key.isNotEmpty()) mapOf("Authorization" to "Bearer ${cfg.key}") else emptyMap()
                val r = JSONObject(post(cfg.url.trimEnd('/') + "/chat/completions", body.toString(), headers))
                r.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                    ?: throw IOException(tr("Pusta odpowiedź modelu.", "Empty response from the model."))
            }
        }

    private fun post(url: String, body: String, headers: Map<String, String>): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 90_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        for ((k, v) in headers) c.setRequestProperty(k, v)
        try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            if (code !in 200..299) {
                val err = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
                val apiMsg = runCatching {
                    val o = JSONObject(err)
                    o.optJSONObject("error")?.optString("message") ?: o.optString("message")
                }.getOrNull().orEmpty().take(200)
                throw IOException(when (code) {
                    400 -> tr("Błędne zapytanie (sprawdź nazwę modelu).", "Bad request (check the model name).")
                    401, 403 -> tr("Nieprawidłowy klucz API albo brak dostępu do modelu.", "Invalid API key or no access to the model.")
                    404 -> tr("Nie znaleziono modelu lub adresu – sprawdź nazwę modelu i adres serwera.", "Model or address not found – check the model name and server address.")
                    429 -> tr("Przekroczony limit zapytań – spróbuj za chwilę.", "Request limit exceeded – try again in a moment.")
                    in 500..599 -> tr("Serwer modelu ma chwilowe problemy (kod $code).", "The model server has temporary problems (code $code).")
                    else -> tr("Serwer odpowiedział kodem $code.", "The server responded with code $code.")
                } + if (apiMsg.isNotEmpty()) " ($apiMsg)" else "")
            }
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: java.net.UnknownHostException) {
            throw IOException(tr("Brak internetu albo błędny adres serwera.", "No internet or wrong server address."))
        } catch (e: java.net.ConnectException) {
            throw IOException(tr("Nie można połączyć się z serwerem modelu – sprawdź adres i czy serwer działa.", "Cannot connect to the model server – check the address and whether the server is running."))
        } catch (e: java.net.SocketTimeoutException) {
            throw IOException(tr("Model nie odpowiedział na czas – spróbuj ponownie.", "The model did not respond in time – try again."))
        } catch (e: IOException) {
            if (e.message?.contains("Cleartext", ignoreCase = true) == true)
                throw IOException(tr("Telefon łączy się tylko przez https:// – podaj adres zaczynający się od https.", "The phone only connects via https:// – enter an address starting with https."))
            throw e
        } finally {
            c.disconnect()
        }
    }

    // ------------------------------------------------------------ odczyt JSON

    /** Odczyt odpowiedzi – odporny na ```json, tekst przed/po obiekcie i brakujące pola. */
    fun parse(text: String, model: String): Feedback {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) throw IOException(tr("Model nie zwrócił oceny w oczekiwanym formacie.", "The model did not return an assessment in the expected format."))
        val o = try { JSONObject(text.substring(start, end + 1)) } catch (e: Exception) {
            throw IOException(tr("Model nie zwrócił oceny w oczekiwanym formacie.", "The model did not return an assessment in the expected format."))
        }
        fun score(key: String): Score {
            val s = o.optJSONObject(key) ?: return Score(null, "")
            val v = s.optDouble("score", Double.NaN)
            return Score(if (v.isNaN()) null else v.toInt().coerceIn(1, 5), s.optString("comment").trim())
        }
        fun strings(key: String): List<String> {
            val arr = o.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }
        }
        val fixes = o.optJSONArray("sentences")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map {
                Fix(it.optString("original").trim(), it.optString("better").trim(), it.optString("why").trim())
            }.filter { it.better.isNotEmpty() && it.better != it.original }.take(3)
        } ?: emptyList()
        return Feedback(score("syntax"), score("sense"), score("task"), fixes,
            strings("strengths").take(3), o.optString("tip").trim(), o.optString("example").trim(), model)
    }

    // ------------------------------------------------------------ ekran wyników

    private fun tone(s: Int?) = when {
        s == null -> Tone.SECONDARY
        s >= 4 -> Tone.GOOD
        s == 3 -> Tone.WARN
        else -> Tone.BAD
    }

    private fun value(s: Int?) = s?.let { "$it/5" } ?: "—"

    /** Nagłówek sekcji (wspólny dla „trwa analiza”, wyniku i błędu). */
    val TITLE = tr("🤖 Składnia i sens (ocena AI)", "🤖 Grammar and sense (AI assessment)")

    fun waitingItems(): List<SpontaneousAnalyzer.Item> = listOf(
        SpontaneousAnalyzer.Item.Line(TITLE, 18f, Tone.TEXT, true, 16),
        SpontaneousAnalyzer.Item.Line(tr("⏳ Model językowy analizuje budowę zdań i sens wypowiedzi…", "⏳ The language model is analysing sentence structure and meaning…"), 16f, Tone.SECONDARY, false, 0)
    )

    fun errorItems(msg: String): List<SpontaneousAnalyzer.Item> = listOf(
        SpontaneousAnalyzer.Item.Line(TITLE, 18f, Tone.TEXT, true, 16),
        SpontaneousAnalyzer.Item.Line(tr("➖ Nie udało się uzyskać oceny: $msg", "➖ Could not get an assessment: $msg"), 16f, Tone.WARN, false, 0),
        SpontaneousAnalyzer.Item.Line(tr("Pozostałe wyniki są zapisane. Ustawienia AI znajdziesz w menu mowy spontanicznej.", "Other results are saved. You can find AI settings in the spontaneous speech menu."),
            14f, Tone.SECONDARY, false, 0)
    )

    fun items(f: Feedback): List<SpontaneousAnalyzer.Item> {
        val out = ArrayList<SpontaneousAnalyzer.Item>()
        fun text(t: String, size: Float, tone: Tone = Tone.TEXT, bold: Boolean = false, top: Int = 0) {
            out += SpontaneousAnalyzer.Item.Line(t, size, tone, bold, top)
        }
        fun card(label: String, s: Score, fallback: String) {
            out += SpontaneousAnalyzer.Item.Card(label, value(s.score), s.comment.ifEmpty { fallback }, tone(s.score))
        }
        text(TITLE, 18f, bold = true, top = 16)
        if (f.strengths.isNotEmpty()) text(f.strengths.joinToString("\n") { "✅ $it" }, 17f, Tone.GOOD, top = 2)
        card(tr("Składnia", "Grammar"), f.syntax, tr("Budowa zdań, odmiana, szyk.", "Sentence structure, word forms, word order."))
        card(tr("Sens i spójność", "Sense and coherence"), f.sense, tr("Czy wypowiedź jest logiczna i zrozumiała.", "Whether the answer is logical and understandable."))
        card(tr("Zgodność z zadaniem", "On task"), f.task, tr("Czy wypowiedź odpowiada na polecenie.", "Whether the answer responds to the instruction."))
        if (f.fixes.isNotEmpty()) {
            text(tr("Można powiedzieć lepiej:", "Could be said better:"), 17f, bold = true, top = 12)
            for (fx in f.fixes) {
                if (fx.original.isNotEmpty()) text(tr("„${fx.original}”", "“${fx.original}”"), 16f, Tone.SECONDARY, top = 6)
                text(tr("➜ „${fx.better}”", "➜ “${fx.better}”"), 17f, Tone.GOOD)
                if (fx.why.isNotEmpty()) text(fx.why, 15f, Tone.TEXT)
            }
        }
        if (f.tip.isNotEmpty()) text("💡 ${f.tip}", 17f, Tone.ACCENT, top = 10)
        if (f.example.isNotEmpty()) {
            text(tr("Przykładowa wersja:", "Example version:"), 16f, bold = true, top = 10)
            text(tr("„${f.example}”", "“${f.example}”"), 16f, Tone.TEXT)
        }
        text(tr("Ocenę przygotował model językowy (${f.model}) na podstawie rozpoznanego tekstu. " +
            "Rozpoznawanie mowy mogło przekręcić niektóre słowa, a AI też może się mylić – traktuj to jako podpowiedź.",
            "This assessment was prepared by a language model (${f.model}) from the recognised text. " +
            "Speech recognition may have garbled some words, and AI can make mistakes too – treat it as a hint."),
            13f, Tone.SECONDARY, top = 8)
        return out
    }

    /** Miary do historii („Postępy”). */
    fun historyValues(f: Feedback): Map<String, Double?> = mapOf(
        "syntax" to f.syntax.score?.toDouble(),
        "sense" to f.sense.score?.toDouble(),
        "onTopic" to f.task.score?.toDouble()
    )
}
