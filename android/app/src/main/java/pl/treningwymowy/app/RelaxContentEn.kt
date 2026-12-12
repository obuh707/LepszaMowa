package pl.treningwymowy.app

import pl.treningwymowy.app.RelaxContent.Pacer
import pl.treningwymowy.app.RelaxContent.Session
import pl.treningwymowy.app.RelaxContent.Step

/** English breathing and relaxation sessions read by the narrator (same structure as RelaxContent). */
object RelaxContentEn {

    val WARMUP = Session("Calm breathing", "🌬", "A minute of calm before the exercises.", listOf(
        Step("Sit comfortably, drop your shoulders and relax your face.", 4),
        Step("Breathe with the circle – the out-breath longer than the in-breath.", 0,
            Pacer(4, 0, 6, reps = 6, inhaleLabel = "Calm breath in through the nose", exhaleLabel = "Long breath out through the mouth")),
        Step("Good. Let's begin – calmly, no rush.", 3)
    ))

    val SESSIONS = listOf(
        Session("Whole-body relaxation", "🧘",
            "A short wind-down at the start of practice – standing or sitting.", listOf(
                Step("Stand or sit comfortably. Put your feet firmly on the floor.", 5),
                Step("Stretch slowly, like a cat after a nap – arms up, back long.", 10),
                Step("If you like, close your eyes. Focus only on your body.", 6),
                Step("Relax your forehead, cheeks and jaw. Teeth slightly apart, tongue soft.", 8),
                Step("Drop your shoulders. Let your arms hang heavy and loose.", 8),
                Step("Now breathe calmly, following the circle on the screen.", 0,
                    Pacer(4, 0, 6, reps = 5, inhaleLabel = "Breathe in", exhaleLabel = "Breathe out")),
                Step("Good. Open your eyes and notice that your body feels looser.", 4)
            )),
        Session("Neck and shoulders", "🙆",
            "Relaxing the area around the larynx – neck and shoulder muscles strongly affect the voice.", listOf(
                Step("Slowly lower your chin towards your chest and come back. Repeat a few times, without jerking.", 15),
                Step("Slowly tilt your head towards your right shoulder, then your left. Gentle movements.", 15),
                Step("Roll your shoulders forwards in circles.", 10),
                Step("Now roll your shoulders backwards.", 10),
                Step("Raise your shoulders up to your ears… and let them drop. Twice more.", 12),
                Step("Shake out your hands, as if shaking off water.", 8),
                Step("Shake out your feet too – first one, then the other. Breathe at your own pace.", 10)
            )),
        Session("Neck – front and sides", "🦒",
            "A gentle stretch for the front of the neck. A tense neck restricts the larynx and tires the voice. You should feel it, but without pain or dizziness.", listOf(
                Step("Sit up straight. Shoulders and jaw loose, teeth slightly apart.", 5),
                Step("Place both hands flat just below your collarbones. Gently move the skin downwards.", 8),
                Step("Keeping your hands there, slowly point your chin towards the ceiling. Lengthen your neck – don't let your head drop back. Breathe calmly.", 15),
                Step("Slowly come back to an upright position.", 5),
                Step("Now both hands under your right collarbone. Point your chin up and slowly turn your head to the left – chin diagonally up. Breathe.", 15),
                Step("Slowly come back to the centre.", 5),
                Step("Hands under your left collarbone. Chin up and slowly turn your head to the right. Breathe calmly.", 15),
                Step("Come back to the centre. Lower your hands and loosely move your shoulders. Your neck should feel lighter.", 6)
            )),
        Session("Tense and relax", "💪",
            "We tense muscles one by one and let go – learning to feel the difference between tension and ease.", listOf(
                Step("Curl your toes tightly… hold… and let go.", 10),
                Step("Tense your thighs and buttocks… hold… and relax.", 10),
                Step("Tighten your stomach… hold… and let go.", 10),
                Step("Make fists and tense your arms… hold… and relax your hands.", 10),
                Step("Raise your shoulders and tense your back… hold… and drop them.", 10),
                Step("Squeeze your eyes shut, purse your lips and tense your cheeks… hold… and relax your face.", 10),
                Step("Now everything at once: breathe in and tense your whole body, counting to five in your head.", 7),
                Step("Let the air out through your mouth and relax completely. Breathe freely.", 10)
            )),
        Session("Stretching and yawning", "🥱",
            "Yawning and humming open the throat and relax the larynx.", listOf(
                Step("Stretch your left arm up and your right leg down. Feel the diagonal stretch.", 8),
                Step("Now the other way: right arm up, left leg down.", 8),
                Step("Both arms up and rise onto your toes. Feel free to yawn.", 8),
                Step("Yawn widely a few times – with an open throat.", 12),
                Step("Gently hum “mmm”, as if something tastes good. No effort, quietly.", 12),
                Step("Smack your lips lightly and babble like a baby – no particular syllables.", 12)
            )),
        Session("Breathing: mouth and nose", "👃",
            "We practise different ways of breathing – calmly, no rush.", listOf(
                Step("First breathe in and out through your mouth.", 0,
                    Pacer(3, 0, 4, reps = 5, inhaleLabel = "In through the mouth", exhaleLabel = "Out through the mouth")),
                Step("Now in through your nose, out through your mouth.", 0,
                    Pacer(3, 0, 5, reps = 5, inhaleLabel = "In through the nose", exhaleLabel = "Out through the mouth")),
                Step("And now the other way: in through your mouth, out through your nose.", 0,
                    Pacer(3, 0, 5, reps = 5, inhaleLabel = "In through the mouth", exhaleLabel = "Out through the nose"))
            )),
        Session("Smell the rose", "🌹",
            "A calm, deep breath in through the nose with a short hold.", listOf(
                Step("Imagine you are smelling a fragrant rose in the garden.", 5),
                Step("Draw the scent in through your nose, hold it for a moment, let it out slowly through your nose.", 0,
                    Pacer(4, 2, 6, reps = 6, inhaleLabel = "Smell the rose", holdLabel = "Remember the scent",
                        exhaleLabel = "Out through the nose"))
            )),
        Session("Warm breath", "🤲",
            "A long, warm out-breath – as if warming your hands in winter.", listOf(
                Step("Hold your hand in front of your mouth.", 4),
                Step("Take a light, deep breath and breathe warm air onto your hand.", 0,
                    Pacer(3, 0, 7, rest = 1, reps = 5, inhaleLabel = "Breathe in", exhaleLabel = "Warm breath out"))
            )),
        Session("Arms and breath", "🙌",
            "Moving your arms helps lengthen the out-breath.", listOf(
                Step("Stand relaxed, arms down.", 4),
                Step("With a quick in-breath raise your arms to the sides; with a slow out-breath through your mouth lower them evenly.", 0,
                    Pacer(2, 0, 7, rest = 1, reps = 5, inhaleLabel = "Breathe in – arms up",
                        exhaleLabel = "Slowly down – breathe out")),
                Step("Finally, a quick breath in and blow air through loose lips like a horse: “brrr”.", 8)
            )),
        Session("Belly breathing", "📕",
            "Breathing “into the belly” – the best support for the voice. Lying down with a book on your belly, or sitting with a hand on your belly.", listOf(
                Step("Lie on your back and put a book on your belly. You can also sit and put a hand on your belly.", 8),
                Step("Breathe in through your nose – so the book or your hand rises. Breathe out through your mouth very slowly – the belly falls.", 0,
                    Pacer(3, 0, 6, rest = 1, reps = 8, inhaleLabel = "Breathe in – belly up",
                        exhaleLabel = "Slow breath out – belly falls")),
                Step("Don't let all the air out – keep a little in reserve. A few more calm breaths.", 0,
                    Pacer(3, 0, 5, reps = 4, inhaleLabel = "Breathe in", exhaleLabel = "Breathe out"))
            )),
        Session("Tension and breath", "✊",
            "A short tension with a held breath, then complete release. Helps get rid of tension after stress.", listOf(
                Step("Sit or lie down comfortably.", 4),
                Step("As you breathe in, tense your whole body, hold the air and the tension, then let everything go as you breathe out.", 0,
                    Pacer(3, 5, 6, rest = 4, reps = 3, inhaleLabel = "Breathe in – tense",
                        holdLabel = "Hold… one, two, three…", exhaleLabel = "Let go – breathe out")),
                Step("Now breathe freely, at your own pace.", 10)
            )),
        Session("Lying-down relaxation", "🌿",
            "A few minutes of rest – best at the end of the day.", listOf(
                Step("Lie comfortably on your back, arms loosely by your sides. Close your eyes.", 8),
                Step("Imagine you are lying in a warm, green meadow. It's quiet and pleasant.", 10),
                Step("Breathe calmly, as if just before falling asleep.", 0,
                    Pacer(4, 0, 6, rest = 2, reps = 6, inhaleLabel = "Calm breath in", exhaleLabel = "Calm breath out")),
                Step("Now stop watching your breath – let it breathe by itself. Just rest.", 45),
                Step("Slowly stretch, yawn and open your eyes.", 8)
            )),
        Session("Before a conversation", "🫶",
            "Two minutes to calm down before an important conversation, phone call or talk.", listOf(
                Step("Notice what you feel – maybe a racing heart, maybe a dry mouth. That's normal and it will pass.", 7),
                Step("Say to yourself: “I'm a little nervous – and that's okay”.", 6),
                Step("Now breathe: the out-breath twice as long as the in-breath. It's the fastest way to slow your body down.", 0,
                    Pacer(3, 0, 6, rest = 1, reps = 6, inhaleLabel = "In through the nose", exhaleLabel = "Long breath out through the mouth")),
                Step("Relax your hands and shoulders. If you can, have a sip of water.", 6),
                Step("Think about what you want to tell the other person – not about how you'll come across.", 7),
                Step("It doesn't have to be perfect. It's enough that it's clear. Good luck!", 4)
            )),
        Session("Dog talk", "🐕",
            "A fun diaphragm exercise: short, energetic “woofs” work the belly muscles.", listOf(
                Step("Put your hand on your belly. Imagine you are a dog answering another dog.", 6),
                Step("Bark briefly and energetically: “woof! woof-woof!”. Feel your belly bounce under your hand.", 15),
                Step("Rest and breathe freely.", 8)
            ))
    )

    val ARTIC_SESSIONS = listOf(
        Session("Tongue", "👅", "A nimble, agile tongue means clear consonants.", listOf(
            Step("Open your mouth wide. Slowly stick your tongue far out and pull it far back. A few times.", 15),
            Step("With the tip of your tongue, touch your upper and lower lip in turn.", 12),
            Step("With your mouth open, lick your lips all round – once to the right, once to the left.", 12),
            Step("With the tip of your tongue, “paint” the roof of your mouth: from the upper teeth backwards.", 10),
            Step("Click your tongue like a pony's hooves.", 10),
            Step("Stick out your tongue and try to reach your nose, then your chin.", 10),
            Step("Quickly and lightly, jaw still: ta-ta-ta, da-da-da, la-la-la, na-na-na.", 15)
        )),
        Session("Lips", "👄", "Lip movement makes vowels and the sounds p, b, m, f, v, w clear.", listOf(
            Step("Alternate: lips in a pout – a wide smile. Clearly, with full movement.", 15),
            Step("Move the pout to the right and to the left.", 10),
            Step("Blow through loose lips like a horse: brrr.", 8),
            Step("Puff out your cheeks and push the air from one to the other.", 12),
            Step("Say with big lip movements: oo – ee, oo – ee, oh – eh, oh – eh.", 12),
            Step("Quickly and clearly: pa-pa-pa, ba-ba-ba, ma-ma-ma, fa-fa-fa, va-va-va.", 15)
        )),
        Session("Jaw and soft palate", "😮", "A loose jaw and an active soft palate – a clean, open sound.", listOf(
            Step("Slowly lower your jaw as far as you can and raise it. Lips and cheeks relaxed.", 12),
            Step("Slowly move your jaw to the right and to the left.", 10),
            Step("Chew imaginary gum – wide and lazy, with your mouth closed.", 10),
            Step("Yawn widely with an open throat. Feel the back of your palate lift.", 10),
            Step("With your mouth open: ka-ga, ka-ga, ka-ga. The back of your tongue is working.", 12),
            Step("Alternately, clearly: ang – ak, eng – ek, ong – ok, ung – uk.", 14)
        )),
        Session("Resonance – humming", "🐝", "Humming “mmm” brings the voice to the front of the face – it sounds fuller and the throat doesn't tire.", listOf(
            Step("Place your hands lightly on your cheeks, without pressing your nose.", 5),
            Step("Breathe in through your nose, and on the out-breath a long “mmmm”. Feel for vibrations under your hands.", 0,
                Pacer(3, 0, 7, rest = 1, reps = 4, inhaleLabel = "In through the nose", exhaleLabel = "mmmmmm…")),
            Step("Now short and bouncy: m, m, m, m, m.", 8),
            Step("The same with “nnnn”.", 0,
                Pacer(3, 0, 6, rest = 1, reps = 3, inhaleLabel = "In through the nose", exhaleLabel = "nnnnnn…")),
            Step("Put your hand on top of your head and hum “mmm” – can you feel the vibrations?", 12),
            Step("From the hum, open up into a vowel: mmmah, mmmoh, mmmeh, mmmoo, mmmee.", 15)
        )),
        Session("Calling across a distance", "📣", "Loud, but not shouting – a voice carried by the breath, not the throat.", listOf(
            Step("Stand relaxed. Imagine someone at the end of a long garden.", 6),
            Step("Breathe in and call calmly, drawing it out: hellooo!, heeey!", 12),
            Step("Syllables with a long vowel: maaa, mooo, meee, mooo, myyy.", 15),
            Step("Call out names: Aaannie! Maaark! Ooolly!", 12),
            Step("Now the same more quietly, as if to someone in the next room – but still clearly.", 12),
            Step("Drop your shoulders, a calm breath out. Your throat should feel loose, not tired.", 6)
        ))
    )

    /** Simple words to read on one breath (own list). Goal: one more word each time. */
    val BREATH_WORDS = ("house, cat, wood, juice, cheese, year, nose, dog, bridge, basket, map, summer, water, owl, leg, hand, hill, field, cinema, street, " +
        "window, table, lamp, mug, plate, fork, scissors, clock, pillow, duvet, sofa, carpet, shelf, wardrobe, door, stairs, balcony, garden, fence, gate, " +
        "road, bicycle, bus, train, tram, plane, ship, harbour, beach, sand, wave, sea, lake, river, stream, meadow, flower, rose, tulip, grass, " +
        "tree, leaf, branch, bark, root, mushroom, blueberry, raspberry, apple, pear, plum, cherry, banana, lemon, tomato, cucumber, carrot, onion, potato, cabbage, " +
        "bread, roll, butter, honey, milk, coffee, tea, soup, porridge, rice, pasta, pie, cake, sugar, salt, pepper, pot, pan, kettle, kitchen, " +
        "fridge, oven, sink, towel, soap, mirror, brush, comb, hat, cap, scarf, gloves, jacket, coat, sweater, shirt, trousers, skirt, dress, shoes, " +
        "socks, button, pocket, bag, wallet, key, phone, book, newspaper, letter, envelope, stamp, pencil, pen, notebook, paper, picture, frame, wall, ceiling, " +
        "floor, tap, bath, shower, candle, matches, torch, battery, radio, television, remote, armchair, chair, desk, drawer, box, sack, tray, bucket, spade, " +
        "rake, watering can, plant, flowerpot, seeds, sun, cloud, rain, wind, storm, rainbow, snow")
        .split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
