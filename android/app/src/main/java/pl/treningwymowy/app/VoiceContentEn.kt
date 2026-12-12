package pl.treningwymowy.app

import pl.treningwymowy.app.VoiceContent.Dim
import pl.treningwymowy.app.VoiceContent.MeaningPair
import pl.treningwymowy.app.VoiceContent.Scene

/** English content for the voice and articulation exercises (same structure as the Polish lists in VoiceContent). */
object VoiceContentEn {

    /**
     * Phrases to intone on two notes. Syllables are separated with “-”, the stressed (high) syllable is written
     * in CAPITALS – English stress is not predictable from spelling, so it is marked by hand.
     */
    val MELODIC_PHRASES = listOf("good MOR-ning", "THANK you VE-ry much", "WA-ter, please", "good NIGHT", "good-BYE",
        "en-JOY your MEAL", "my NAME is", "I'd LIKE some TEA", "WHERE'S the BATH-room", "HELP me, please", "have a NICE day",
        "O-pen the WIN-dow", "CLOSE the DOOR", "ALL the BEST", "I'm HUN-gry", "TIME for BED", "I'm WAIT-ing for you",
        "I FEEL fine", "CALL me LA-ter", "I LOVE you ALL", "SA-tur-day to-MOR-row", "LOVE-ly WEA-ther")

    val NOISE_LABELS = listOf("☕ café chatter", "🚗 street", "📺 static")
    val NOISE_LEVEL_LABELS = listOf("1 very quiet", "2 quiet", "3 medium", "4 loud")

    val WALK_TOPICS = listOf("Talk about what you ate today and what you like to eat.", "Talk about what your home looks like.",
        "Talk about your favourite place for a walk.", "Describe what you did yesterday from morning to evening.",
        "Talk about your family.", "Talk about your last holiday.", "Talk about how to make your favourite dish.")

    val TONGUE_TWISTERS = listOf(
        "Red lorry, yellow lorry, red lorry, yellow lorry.",
        "She sells seashells by the seashore.",
        "Peter Piper picked a peck of pickled peppers.",
        "How much wood would a woodchuck chuck if a woodchuck could chuck wood?",
        "Unique New York, unique New York, you know you need unique New York.",
        "Six slippery snails slid slowly seaward.",
        "Fresh French fried fish.",
        "A big black bug bit a big black bear.",
        "Fred fed Ted bread, and Ted fed Fred bread.",
        "Betty Botter bought some butter, but the butter Betty bought was bitter.",
        "I scream, you scream, we all scream for ice cream.",
        "Lesser leather never weathered wetter weather better.",
        // th
        "Three thin thinkers thinking thick thoughtful thoughts.",
        "The thirty-three thieves thought that they thrilled the throne throughout Thursday.",
        "Thank the other three brothers of their father's mother's brother's side.",
        // s, sh, ch
        "Sheep should sleep in a shed.",
        "Silly Sally swiftly shooed seven silly sheep.",
        "Chester chooses chestnuts, cheddar cheese with chewy chives.",
        "Which witch is which?",
        "Sixish, sixish, sixish.",
        // r and l
        "Larry sent the latter a letter later.",
        "Rolling red wagons rattled down the rocky road.",
        "Lovely lemon liniment.",
        "Truly rural, truly rural, truly rural.",
        "A really leery Larry rolls readily to the road.",
        // back and lip sounds
        "Greek grapes, Greek grapes, Greek grapes.",
        "Can you can a can as a canner can can a can?",
        "Gig whip, gig whip, gig whip.",
        "Bad money, mad bunny.",
        "Mummies make money.",
        "Vincent vowed vengeance very vehemently.",
        "Willy's real rear wheel.",
        "Five frantic frogs fled from fifty fierce fishes.",
        // clusters
        "Strict strong stringent striped straps.",
        "Crisp crusts crackle crunchily.",
        "Six thick thistle sticks.",
        "The sixth sick sheikh's sixth sheep's sick."
    )

    /** The same words – once as a question, once as a statement (only the intonation changes). */
    val INTONATION_BASES = listOf(
        "You're going home", "Mum is back already", "It's going to rain tomorrow", "This is your book",
        "You bought bread", "You locked the door", "The train has already left", "You're free this evening",
        "Dinner is ready", "The doctor called you", "You like coffee with milk", "We're meeting on Sunday",
        "The children are asleep", "The shop is open", "Grandma is coming on Saturday", "It's snowing",
        "You turned off the light", "You'll have dinner with us", "The dog has been for a walk", "The bus is late",
        "You like pancakes", "You've read this book", "The cat got onto the roof", "You have a ticket",
        "The water is boiling", "We're going to the lake tomorrow", "You got my message", "The postman has been",
        "You know the way", "That was your idea"
    )

    val DIM_LABELS = mapOf(Dim.PITCH to "higher", Dim.LOUD to "louder", Dim.LONG to "longer")

    val MEANING_PAIRS = listOf(
        MeaningPair("high", "low", Dim.PITCH, "“high” – with a high voice, “low” – with a low one"),
        MeaningPair("up", "down", Dim.PITCH, "“up” – the pitch goes up, “down” – it goes down low"),
        MeaningPair("little bird", "big bear", Dim.PITCH, "little bird thin and high, big bear low and heavy"),
        MeaningPair("loud", "quiet", Dim.LOUD, "“loud” – with a strong voice, “quiet” – almost a whisper"),
        MeaningPair("noise", "silence", Dim.LOUD, "“noise” – loud and hard, “silence” – soft and quiet"),
        MeaningPair("huge", "tiny", Dim.LOUD, "“huge” – wide and strong, “tiny” – small and quiet"),
        MeaningPair("long", "short", Dim.LONG, "“long” – stretch the word, “short” – short and quick"),
        MeaningPair("slowly", "quickly", Dim.LONG, "“slowly” – stretch every syllable, “quickly” – in one breath"),
        MeaningPair("far away", "close", Dim.LONG, "“far away” – as if calling into the distance, drawn out; “close” – short")
    )

    val DDK_VARIANTS = listOf("pa-pa-pa", "ta-ta-ta", "ka-ka-ka", "pa-ta-ka",
        "ba-da-ga", "pat-a-cake", "but-ter-cup", "tick-tock tick-tock")

    val EMOTION_SENTENCES = listOf(
        "You came back early.", "We're going to the seaside tomorrow.", "This is your present.", "The train has arrived.",
        "We've only got five minutes left.", "The neighbour called you.", "I bought a new coat.",
        "It's going to snow today.", "We'll meet on Saturday.", "Someone left the window open.",
        "Dinner is on the table.", "We won the match.",
        "Someone is knocking at the door.", "The lights went out.", "Grandma is coming tomorrow.", "We've run out of milk.",
        "I got a letter from the council.", "It's raining.", "The bus has just left.", "I won a hundred pounds.",
        "The cat brought in a mouse.", "They've invited us to a wedding.", "The shop is already closed.", "This film is three hours long.",
        "The neighbours are renovating again.", "We have a new grandson.", "The keys are still at home.", "The doctor wants to see me.",
        "The first snow has fallen.", "That's the last piece of cake."
    )

    /** (instruction, short name) – three random ones per round. Short names are matched in VoiceExerciseAnalyzer. */
    val EMOTIONS = listOf(
        "with joy" to "joy", "with sadness" to "sadness", "with surprise" to "surprise",
        "with anger" to "anger", "calmly, like a newsreader" to "calm",
        "with pride" to "pride", "with worry" to "worry"
    )

    val SCENES = listOf(
        Scene("At the café", listOf(
            "Hello! What can I get you?" to "e.g. coffee, tea, a cake",
            "Large or small?" to "choose and say what you'd like with it",
            "Anything else with that?" to "maybe something sweet?",
            "Will you pay by card or cash?" to "answer and say thank you",
            "Thank you, enjoy! Come again." to "say goodbye")),
        Scene("Phoning the clinic", listOf(
            "Good morning, the clinic, how can I help?" to "introduce yourself and say why you're calling",
            "Which doctor would you like to see?" to "name the doctor or the specialty",
            "What's your phone number?" to "give the number, digit by digit",
            "Would Tuesday at ten suit you?" to "agree or suggest another time",
            "Fine, you're booked in. Please come ten minutes early." to "say thank you and goodbye")),
        Scene("Asking the way", listOf(
            "Excuse me, do you know how to get to the station?" to "explain the way",
            "Is it far? Can I walk there in ten minutes?" to "estimate the distance",
            "Is there a shop on the way?" to "describe what's on the way",
            "Thank you so much for your help!" to "reply politely")),
        Scene("In a shop", listOf(
            "Hello, can I help you?" to "say what you're looking for",
            "What size are you?" to "give your size or describe it",
            "We have it in black and navy. Which do you prefer?" to "choose and say why",
            "The fitting room is on the left. Does it fit?" to "say whether it fits",
            "Would you like it gift-wrapped?" to "answer")),
        Scene("Chatting with a neighbour", listOf(
            "Hello! I haven't seen you for ages. How are things?" to "tell them how you are",
            "And how's the family?" to "talk about your loved ones",
            "Are you going anywhere this weekend?" to "talk about your plans",
            "Did you hear they're going to dig up our street?" to "give your opinion",
            "Well, see you around!" to "say goodbye")),
        Scene("At the doctor's", listOf(
            "Hello, please take a seat. What brings you here today?" to "describe what's wrong",
            "How long has this been going on?" to "say since when",
            "Are you taking any medication?" to "list your medicines or say no",
            "All right, I'll write you a prescription. Any other questions?" to "ask a question or say thank you"))
    )

    val EXTRA_READING_TEXTS = listOf(
        "Autumn in the park" to "In autumn the park looks completely different from in summer. The leaves on the trees turn " +
            "yellow, orange and red. The wind blows them onto the paths, and children happily run through the " +
            "rustling piles. Squirrels gather nuts and hide them for the winter. Older people sit on the benches " +
            "and turn their faces to the last warm rays of the sun. In the evening it gets chilly, " +
            "so the walkers button up their coats and head home for a hot cup of tea.",
        "Saturday market" to "Every Saturday there is a market in the town square. Farmers bring fresh vegetables, fruit, eggs " +
            "and homemade cheese. Mrs Brown sells honey from her own beehives, and her husband sells pickles. " +
            "Customers come early in the morning to pick the best produce. You can have a chat here, " +
            "ask for a recipe and try something new. Around midday the stalls empty, " +
            "and the sellers pack up their crates and drive home."
    )
}
