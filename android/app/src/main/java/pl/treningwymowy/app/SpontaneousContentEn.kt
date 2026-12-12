package pl.treningwymowy.app

import pl.treningwymowy.app.SpontaneousContent.HTopic
import pl.treningwymowy.app.SpontaneousContent.Intro
import pl.treningwymowy.app.SpontaneousContent.Joke
import pl.treningwymowy.app.SpontaneousContent.OpenQ
import pl.treningwymowy.app.SpontaneousContent.Plan
import pl.treningwymowy.app.SpontaneousContent.Scenario
import pl.treningwymowy.app.SpontaneousContent.Sense
import pl.treningwymowy.app.SpontaneousContent.Series
import pl.treningwymowy.app.SpontaneousContent.Story
import pl.treningwymowy.app.SpontaneousContent.Thing

/** English content for the spontaneous speech tasks (same structure as the Polish lists in SpontaneousContent). */
object SpontaneousContentEn {

    val INJECT_TOPICS = listOf("My strangest day", "A trip that went wrong", "Visiting a neighbour",
        "An ordinary morning that became extraordinary", "Shopping at the market", "A train journey")
    val INJECT_WORDS = listOf("umbrella", "elephant", "rocket", "grandma", "pizza", "lighthouse", "penguin", "watch", "bicycle",
        "cake", "hat", "cucumber", "letter", "guitar", "dragon", "rain", "phone", "bucket", "piano", "cactus",
        "balloon", "key", "cow", "train", "ice cream")

    val SIMILAR_PAIRS = listOf("a cat and an armchair", "a dog and an umbrella", "a grandmother and a library", "a fish and a bicycle",
        "an elephant and a wardrobe", "a bee and a factory", "a child and a garden", "a tortoise and a bus", "a hen and an alarm clock",
        "a horse and a train", "a flower and a telephone", "a bird and a plane", "bread and a book", "the moon and a clock")
    val SIMILAR_MARKERS = listOf("both", "also", "too", "as well", "the same", "similar", "similarly", "just like", "just as",
        "each of them", "neither", "either", "in common", "likewise", "so does", "so is", "so can")

    val STORY_STARTS = listOf(
        "I opened the door, and on the doormat there was a parcel with my name on it – but no sender…",
        "The phone rang at three in the morning. It was a voice I hadn't heard for years…",
        "Someone left a suitcase on the bus. The driver looked at me and said, “You take it”…",
        "This morning the neighbours' dog brought me an old, rusty key…",
        "In the attic, under an old blanket, I found a notebook that said “Do not open before Christmas”…",
        "I got off the train at a station that wasn't on any map…",
        "Grandma said, “I have a secret for you, but you have to promise me something”…",
        "When I came back from holiday, there was a tent in my garden…")

    val EXPLAIN_TOPICS = listOf("How do you make a cup of tea?", "How do you boil an egg?", "How do you send a text message?",
        "How do you get from your home to the nearest shop?", "How do you plant a flower in a pot?", "How do you sew on a button?",
        "How do you make a good sandwich?", "How do you start the washing machine?", "How do you prepare for a doctor's appointment?",
        "How do you take a photo with your phone and send it to your family?")
    val ORDER_WORDS = listOf("first", "firstly", "at first", "to start", "then", "next", "after that", "afterwards", "later",
        "finally", "in the end", "lastly", "before", "when", "once", "now", "second", "third")

    val MORAL_TOPICS = listOf("A time when I made a mistake…", "The day someone helped me",
        "Something a child or grandchild taught me", "A time when I was scared but tried anyway",
        "Advice I was given that turned out to be right", "My first day somewhere new")
    val MORAL_STEPS = listOf("Spark – what happened (a specific situation)", "Change – what changed in you or in the hero",
        "Lesson – what it teaches the listener")

    val COMPLIMENTS = listOf("You look lovely today!", "That dinner you cooked yesterday was great!", "You have a really beautiful garden.",
        "What you said at the meeting was very wise.", "Nice sweater – it really suits you.", "You sing beautifully!",
        "Everything went well thanks to you.", "You speak so well – clearly and calmly.", "You have a great memory for names!")
    val THANKS = listOf("thank you", "thanks", "that's kind", "that's very kind", "how kind", "i appreciate", "nice of you",
        "that's nice", "that's lovely", "glad you", "so sweet")
    val DISMISS = listOf("it's nothing", "it was nothing", "no big deal", "not really", "oh stop", "stop it", "don't be silly",
        "anyone could", "oh please", "this old thing", "nothing special", "not at all", "you're just saying")
    val COUNTER = listOf("you too", "so do you", "so are you", "you as well", "same to you", "so have you")

    val PRAISE_SITUATIONS = listOf("A neighbour helped you carry your shopping up to the third floor.",
        "Your granddaughter taught you how to send photos from your phone.", "A friend organised a trip to the cinema for everyone.",
        "The receptionist at the clinic patiently explained everything to you.", "Your son fixed your dripping tap.",
        "A friend baked a cake for your birthday.", "The bus driver waited for you to catch up.",
        "Your speech therapist patiently practised the exercises with you.")
    val EFFECT_WORDS = listOf("thanks to that", "thanks to you", "because", "now i can", "now i", "made it easier", "it helped",
        "really helped", "helped me", "it meant", "means a lot", "meant a lot", "made my day", "so that", "so much easier")

    val INTROS = listOf(
        Intro("Mutual friend", "At your cousin's birthday party, the person next to you – you've heard – works with your brother.",
            "Start with the person you both know: “I think you know my brother…?”, then your name."),
        Intro("Mutual friend", "At a wedding, someone at your table went to school with your best friend.",
            "A shared friend is a ready-made topic: “I hear you know Barbara…”."),
        Intro("Direct", "At a residents' meeting, a new neighbour sits down next to you. You haven't met yet.",
            "Simplest: “Hello, I'm … from the third floor”, and one question."),
        Intro("Direct", "First day at a class (e.g. swimming, a choir, a computer course). The person next to you is also new.",
            "A greeting, your name and something about the situation: “First time here too?”."),
        Intro("Getting something done", "You go up to the shop manager because you want to talk about a faulty washing machine.",
            "Be specific: greeting, your full name, the issue in one sentence, ask for a moment of their time."),
        Intro("Getting something done", "You phone the clinic to book an appointment with a new doctor.",
            "No long introduction: who you are and what you need."),
        Intro("Getting something done", "You stop the building manager in the corridor because the stairwell light hasn't worked for a week.",
            "Greeting, who you are, the issue in one sentence and a request."),
        Intro("Reminder", "In a shop you see someone you met on holiday last summer. They don't seem to recognise you.",
            "“I think we've met – we met in …”, then your name and a detail from that time."),
        Intro("Reminder", "At a local fair you go up to a former colleague you haven't seen for a few years.",
            "Remind them where you know each other from and ask how they are."),
        Intro("Asking the way", "You're in a strange town looking for the post office. An older lady is waiting at the bus stop.",
            "“Excuse me, do you know where…?” – then you can add something of your own."),
        Intro("Asking the way", "At a big fair you're looking for the honey stall. Someone with an organiser's badge walks past.",
            "Short, polite, with a thank-you at the end."),
        Intro("Compliment", "At an exhibition, someone has been looking at the same painting as you for a long time.",
            "Start with what you're both looking at: “Beautiful colours, aren't they? What do you think?”.")
    )
    val INTRO_PHRASES = listOf("my name is", "my name's", "i'm", "i am", "this is", "call me", "name is")
    val GREETINGS = listOf("hello", "hi", "hey", "good morning", "good afternoon", "good evening", "excuse me", "sorry", "morning")

    val RALLY_LINES = listOf(
        "I went fishing at the lake at the weekend.",
        "Yesterday I baked sourdough bread for the first time.",
        "I've signed up for a dance class.",
        "My granddaughter taught me how to take photos with my phone.",
        "We went to the mountains on Sunday, but the weather surprised us.",
        "I bought an electric bike.",
        "Last night I watched an old film from when I was young.",
        "I planted tomatoes in the garden.",
        "My dog has learned a new trick.",
        "I've just come back from a health spa.",
        "I'm reading a book about the history of our town.",
        "We're moving house next month."
    )
    val RALLY_STEPS = listOf("Reaction – what you think or feel about it", "Something of your own on the topic", "A question back")

    val PARAPHRASE_LINES = listOf(
        "I'm fed up with the roadworks on our street. I'm stuck in traffic every day, and the bus is late anyway.",
        "I don't know whether to go to the class reunion. I want to see everyone, but I'm afraid I won't recognise anybody.",
        "My son wants me to move closer to them, but I have friends here, my allotment and all my favourite places.",
        "The doctor told me to walk more, but when it's cold and slippery I'm simply afraid to go out.",
        "I got a new task at work, and it's a sort of promotion, but I feel nobody has explained what it's really about.",
        "The grandchildren visit less and less. I understand they have their own lives, but it makes me a bit sad.",
        "I'd like to learn how to use a computer, but everything is so fast and I don't want to keep asking for help.",
        "My neighbour suggested we go for walks together. Nice idea, except she walks really fast.",
        "I'm wondering whether to get a dog. I'd feel less lonely, but I don't know if I can manage the daily walks.",
        "Nobody listened to me at the meeting again. I was talking about something important, and everyone was chatting about something else."
    )
    val PARAPHRASE_STARTS = listOf("if i understand", "if i understood", "if i've got this right", "so you're saying", "so you are saying",
        "you're saying", "you mean", "in other words", "what i'm hearing", "it sounds like", "sounds like", "so", "so basically")

    val I_SITUATIONS = listOf(
        "For a week, the upstairs neighbour has been playing loud music late in the evening.",
        "A friend was half an hour late again and didn't let you know.",
        "Someone in your family keeps interrupting you when you speak.",
        "Your neighbour has blocked your garage exit with his car once again.",
        "A friend borrowed a book from you six months ago and hasn't given it back.",
        "Someone close to you does everything for you, even though you want to manage on your own.",
        "In the queue at the doctor's, someone goes in ahead of you “just for a minute”.",
        "Your grandson sits glued to his phone at every meal."
    )
    val I_STEPS = listOf("What happened – just the facts, no judgements", "How you feel about it or what effect it has",
        "What you are asking for – specifically and politely")
    val BLAME_PHRASES = listOf("always", "never", "again", "as usual", "because of you", "your fault", "what's wrong with you",
        "you don't care", "selfish", "typical", "you never", "you always")
    val I_GOOD = listOf("i feel", "i'm worried", "i am worried", "it bothers me", "it worries me", "it matters to me", "i'd like",
        "i would like", "please", "could you", "would you", "can we", "could we", "thank you", "i'd prefer", "i would prefer",
        "it upsets me", "i'm upset")

    // ------------------------------------------------------- speaking plans

    val PLAN_WHAT = Plan("What? – So what? – Now what?",
        listOf("What? – what I'm talking about", "So what? – why it matters", "Now what? – what I suggest"),
        "A universal plan for conversations, meetings and small talk.")
    val PLAN_PSB = Plan("Problem – Solution – Benefit",
        listOf("Problem – what isn't working", "Solution – what exactly to do", "Benefit – what we gain from it"),
        "A plan for persuading and making suggestions.")
    val PLAN_ANSWER = Plan("Answer – Example – Why",
        listOf("Answer in one sentence", "An example that illustrates it", "Why it matters to the person asking"),
        "A plan for an unexpected question.")
    val PLAN_COMPARE = Plan("Similarities – Differences – Conclusion",
        listOf("What they have in common", "How they differ", "Conclusion – what I choose and why"),
        "A plan for comparing two things.")
    val PLAN_TOAST = Plan("Toast",
        listOf("What we are celebrating", "What connects me with this person", "A short memory", "Thanks and best wishes"),
        "A plan for a toast, good wishes or a speech at a special occasion.")
    val PLAN_SORRY = Plan("Apology",
        listOf("I admit what I did", "I understand how it affected you", "What I will do to put it right"),
        "Short, no excuses and no “but”.")
    val PLAN_FEEDBACK = Plan("Kind feedback",
        listOf("What I noticed – just the facts", "What effect it has", "A question: how do you see it?", "What I suggest for the future"),
        "A plan for giving feedback without hurting anyone.")
    val PLAN_STORY = Plan("Story with a point",
        listOf("Hero – who and where", "Trouble – what went wrong", "Spark – what helped", "Change – what changed", "Point – what it teaches"),
        "A plan for a personal story people will remember.")
    val PLAN_REQUEST = Plan("Request with a reason",
        listOf("Ask politely", "Explain why", "Offer a choice", "Make sure you agree"),
        "People agree more readily when they know “why” and have a choice.")

    val SCENARIOS: List<Scenario> = listOf(
        Scenario(PLAN_WHAT, "A neighbour asks what's new in your neighbourhood."),
        Scenario(PLAN_WHAT, "Tell your family about a news story you recently heard on the radio or TV."),
        Scenario(PLAN_WHAT, "At a residents' meeting you're asked for your opinion about a new car park."),
        Scenario(PLAN_WHAT, "A friend asks whether it's worth joining the class you go to."),
        Scenario(PLAN_WHAT, "The doctor asks how you've been feeling since your last visit."),
        Scenario(PLAN_WHAT, "A friend asks how your weekend was."),
        Scenario(PLAN_PSB, "Suggest a family walk on Sunday instead of watching TV."),
        Scenario(PLAN_PSB, "Persuade your neighbours to plant flowers together in front of the building."),
        Scenario(PLAN_PSB, "Suggest a shorter way of running meetings at work or at your club."),
        Scenario(PLAN_PSB, "Persuade your grandson or a friend to put the phone away at dinner."),
        Scenario(PLAN_PSB, "Suggest a better way to share the housework."),
        Scenario(PLAN_ANSWER, "Someone asks: “What's your favourite time of day?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “What do you like most about your town?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “What has life taught you?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “How do you deal with stress?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “What advice would you give your younger self?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “Why do you practise your pronunciation?”"),
        Scenario(PLAN_COMPARE, "Compare summer and winter."),
        Scenario(PLAN_COMPARE, "Compare travelling by train and by car."),
        Scenario(PLAN_COMPARE, "Compare shopping at a local shop and at a big supermarket."),
        Scenario(PLAN_COMPARE, "Compare reading a book and watching a film."),
        Scenario(PLAN_COMPARE, "Compare a dog and a cat as a pet."),
        Scenario(PLAN_COMPARE, "Is it better to live in the country or in the city?"),
        Scenario(PLAN_COMPARE, "Is it better to get up early or to work late?"),
        Scenario(PLAN_COMPARE, "Is a holiday by the sea better than one in the mountains?"),
        Scenario(PLAN_ANSWER, "Someone asks: “Which is better – a letter or a phone call?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “Is it worth having a garden?”"),
        Scenario(PLAN_ANSWER, "Someone asks: “What's the best season for a walk?”"),
        Scenario(PLAN_TOAST, "Raise a toast at a friend's birthday party."),
        Scenario(PLAN_TOAST, "Say a few words at your friends' wedding anniversary."),
        Scenario(PLAN_TOAST, "Say goodbye to a colleague who is retiring."),
        Scenario(PLAN_TOAST, "Thank the hosts at the end of a family dinner."),
        Scenario(PLAN_SORRY, "You were half an hour late for a meeting."),
        Scenario(PLAN_SORRY, "You forgot a loved one's birthday."),
        Scenario(PLAN_SORRY, "You borrowed a book and damaged it."),
        Scenario(PLAN_SORRY, "You interrupted someone mid-sentence in front of everyone."),
        Scenario(PLAN_FEEDBACK, "Your neighbour often plays loud music late in the evening."),
        Scenario(PLAN_FEEDBACK, "A colleague often speaks very fast at meetings and is hard to understand."),
        Scenario(PLAN_FEEDBACK, "Someone in the family regularly leaves a mess in the kitchen."),
        Scenario(PLAN_STORY, "Tell about a time you were afraid of something but did it anyway."),
        Scenario(PLAN_STORY, "Tell about a time when something went completely differently from what you planned."),
        Scenario(PLAN_STORY, "Tell about a person who gave you good advice at a difficult moment."),
        Scenario(PLAN_STORY, "Tell how you learned something difficult."),
        Scenario(PLAN_STORY, "Tell about a day that changed your plans."),
        Scenario(PLAN_REQUEST, "Ask your neighbour not to park in front of your gate."),
        Scenario(PLAN_REQUEST, "Ask your family to keep it quieter on Sunday mornings."),
        Scenario(PLAN_REQUEST, "Ask a shop to exchange something without a receipt."),
        Scenario(PLAN_REQUEST, "Ask a friend to pay back the money they borrowed.")
    )

    val PRODUCTS = listOf("an umbrella", "a scooter", "a vacuum cleaner", "an alarm clock", "wellington boots", "a flask", "binoculars",
        "a ladder", "a picnic basket", "a torch", "a rocking chair", "a bicycle", "a kettle", "a dictionary",
        "a pot of basil", "a warm scarf", "a thousand-piece jigsaw", "a hammock", "sun cream",
        "a wall calendar", "gardening gloves", "a piano", "a paper map", "an umbrella for a dog")
    val BUYERS = listOf("a firefighter", "a grandmother", "an astronaut", "a teacher", "a fisherman", "a circus clown",
        "a chef", "a postman", "a student", "a farmer", "an airline pilot", "a librarian",
        "a footballer", "a penguin", "the Queen", "a detective", "a gardener", "a taxi driver")

    val SPINE_STEPS = listOf("Once upon a time…", "Every day…", "Until one day…",
        "Because of that…", "And because of that…", "Until finally…", "And ever since then…")
    val SPINE_HEROES = listOf("an old lighthouse keeper by the sea", "a little owl in a city park", "a forgetful wizard",
        "a postman in a mountain village", "a cat who didn't like milk", "a baker from a small town",
        "a chatty parrot", "a shy dragon", "a grandmother who loved cycling", "a watchmaker from York",
        "a hedgehog who was afraid of the dark", "a ship's captain without water", "a cleaning robot", "a girl with a kite")

    val BREVITY_TOPICS = listOf("How was your day yesterday?", "Tell me about your favourite place.",
        "How do you make a good cup of tea?", "What was the last film or book you remember about?",
        "What did you do for a living?", "Tell me about your hobby.", "What is your neighbourhood like?",
        "How do you look after your health?", "Tell me about your family.", "How do you spend your Sundays?",
        "What is worth seeing in your town?", "Describe your favourite dish.")

    val YES_AND_PROMPTS = listOf(
        "Let's have a picnic by the river on Saturday.", "Let's get a dog.", "Let's paint the kitchen yellow.",
        "Let's go to the seaside in the summer.", "Let's bake a cake today.", "Let's make a little garden on the balcony.",
        "Let's have a family games night.", "Let's learn to dance.", "Let's go to a concert.",
        "Let's throw a surprise party for our neighbour.", "Let's start going for a walk every day.",
        "Let's write a cookbook together.", "Let's tidy up the cellar.", "Let's build a bird feeder.",
        "Let's cycle to the next village.", "Let's record a song together.",
        "Let's rearrange the living room.", "Let's open a little café.")

    val RAMBLES = listOf(
        Story("Residents' meeting",
            "So, you know, I went to that meeting yesterday, because I didn't have anything else to do anyway, " +
            "and they talked for ages about all sorts of things, the bins, who has the key to the cellar, " +
            "but the main thing was that from next month the lift is being repaired, and for two weeks " +
            "we'll have to use the stairs. So it's better to do the shopping beforehand.",
            listOf("lift", "repair", "stairs", "weeks")),
        Story("At the doctor's",
            "Listen, I went to the clinic today, the queue was unbelievable, the receptionist was explaining " +
            "something about a new system, I didn't understand a word, but in the end I got in to see the doctor. " +
            "And he said my results are good, I just need to walk more and drink more water. " +
            "I have to come back for a check-up in six months.",
            listOf("results", "good", "walk", "water", "check")),
        Story("The trip",
            "Anne called about that trip, you know, the one to the Lake District, and she said the coach had already " +
            "been booked, but something changed with the company, she went on about it for ages, anyway the trip " +
            "is moving from Friday to Saturday morning, we meet at seven outside the church, and the money is due by Wednesday.",
            listOf("lake", "Saturday", "seven", "church", "money", "Wednesday")),
        Story("New phone",
            "I finally bought that phone, but you won't believe how long it took me to choose, I went round the shops, " +
            "read reviews, asked my neighbour who knows about these things. And you know what? I got one with big letters " +
            "and a loud ringtone, because I couldn't hear anything on the old one, and the battery lasts almost a week.",
            listOf("phone", "letters", "ring", "battery", "week")),
        Story("The allotment",
            "I was at the allotment and I was thinking, something is off this year, the weather's strange, cold one day, " +
            "hot the next, my neighbour says it's the wind, I don't know. Anyway, the tomatoes didn't grow this year, " +
            "but there were so many strawberries that I made twenty jars of jam.",
            listOf("tomatoes", "didn't", "strawberries", "jars", "jam")),
        Story("Grandpa's birthday",
            "Mum asked me to tell you, but first she told me about her neighbour and how butter has gone up in the shop, " +
            "and then finally she said we're having Grandpa's birthday on Sunday at two o'clock at Aunt Barbara's, " +
            "and you're supposed to bring a salad.",
            listOf("birthday", "grandpa", "Sunday", "two", "Barbara", "salad")),
        Story("The library",
            "You know, I went to the library, the one on the corner where the post office used to be, and the librarian, " +
            "a very nice lady by the way, told me her daughter is studying in Manchester. But anyway: the library will be " +
            "closed for the whole of August, so the books have to be returned by the end of July.",
            listOf("library", "closed", "August", "books", "July"))
    )

    val THINGS = listOf(
        Thing("🍎", "apple"), Thing("🚲", "bicycle"), Thing("☂️", "umbrella"), Thing("🔑", "key"),
        Thing("🐟", "fish"), Thing("⏰", "alarm clock"), Thing("🥕", "carrot"), Thing("🪑", "chair"),
        Thing("🐶", "dog"), Thing("🚗", "car"), Thing("📚", "books"), Thing("🎈", "balloon"),
        Thing("🍌", "banana"), Thing("🏠", "house"), Thing("✏️", "pencil"), Thing("🧦", "socks"),
        Thing("🥛", "milk"), Thing("🌳", "tree"), Thing("🐱", "cat"), Thing("⚽", "ball"),
        Thing("🎩", "hat"), Thing("🔨", "hammer"), Thing("🕯️", "candle"), Thing("🦆", "duck"),
        Thing("🍞", "bread"), Thing("🥄", "spoon"), Thing("👓", "glasses"), Thing("📞", "phone"),
        Thing("🌻", "sunflower"), Thing("🍓", "strawberry"), Thing("🚂", "train"), Thing("✂️", "scissors"),
        Thing("🐸", "frog"), Thing("🧀", "cheese"), Thing("🎸", "guitar"), Thing("👟", "shoe")
    )

    val QUESTIONS = listOf(
        "Who is the most interesting person you have ever met?",
        "Where would you most like to travel, and why there?",
        "What event changed your life the most?",
        "What is the most spontaneous thing you have ever done?",
        "Who did you learn the most from in your life?",
        "What dream would you still like to fulfil?",
        "What trait did you get from your mother or father?",
        "What music do you like to listen to, and when?",
        "What is your favourite dish, and who cooks it best?",
        "What pet did you have, or would you like to have – and why?",
        "How do you make your favourite tea or coffee?",
        "Tell me about the place where you grew up.",
        "What does your typical morning look like?",
        "Tell me about the most interesting journey of your life.",
        "What is your favourite dish and how is it made?",
        "Tell me about your first job.",
        "What do you like doing in your free time?",
        "Which season do you like best, and why?",
        "Tell me about an important person in your life.",
        "What were holidays like in the home you grew up in?",
        "Describe your flat or house.",
        "What book or film do you remember recently? What was it about?",
        "If you could go anywhere, where would you go and why?",
        "Tell me how your day went yesterday.",
        "How would you explain the way from your home to the nearest shop?",
        "Tell me about an animal you had or like.",
        "What did you learn at school that is still useful today?",
        "How do you make scrambled eggs? Describe every step.",
        "Tell me about your favourite place for a walk.",
        "What changes in the world have surprised you most in recent years?",
        "Tell me about something funny that happened in the past.",
        "What was your wedding day or another important celebration like?",
        "What are your plans for the coming week?",
        "What would you take with you to a desert island, and why?",
        "Tell me about your hobby – how did it start?",
        "How do you look after your plants or garden? And if you don't have a garden – what would you like it to be like?",
        "Describe the way to work or school that you used to travel every day.",
        "What music do you like? When do you listen to it?",
        "Tell me about your town – what is worth seeing there?",
        "How do you get ready for a holiday?"
    )

    val CATEGORIES = listOf(
        "animals", "fruit", "vegetables", "cities", "first names", "jobs", "furniture",
        "parts of the body", "colours", "things in the kitchen", "flowers and plants", "vehicles",
        "tools", "sports", "clothes", "drinks", "birds", "countries",
        "things in the bathroom", "words beginning with M", "words beginning with S", "words beginning with P"
    )

    val STORIES = listOf(
        Story("Lost keys",
            "Anne came home from work in the evening and couldn't find her keys. She searched her handbag and her coat pockets. " +
            "She called her neighbour, who had a spare set. It turned out she had left the keys in the door that morning, " +
            "and her neighbour had put them away so that nobody would take them.",
            listOf("Anne", "work", "keys", "handbag", "neighbour", "spare", "door", "morning", "away")),
        Story("Mushroom picking",
            "On Saturday, Grandpa took his grandson Tom to the forest to pick mushrooms. They took two baskets and some sandwiches. " +
            "Tom found a big mushroom under an old oak tree. On the way back it started to rain, " +
            "so they sheltered in the forester's lodge, where the forester gave them hot tea.",
            listOf("grandpa", "Tom", "forest", "mushrooms", "basket", "oak", "rain", "forester", "tea")),
        Story("The birthday cake",
            "Kate wanted to bake her mum a cake for her birthday. She bought flour, eggs and strawberries. " +
            "Unfortunately, the oven broke halfway through baking. Kate asked her grandmother for help, " +
            "who lived one floor below. The cake turned out wonderfully, and Mum was very moved.",
            listOf("Kate", "cake", "mum", "birthday", "strawberries", "oven", "broke", "grandmother", "moved")),
        Story("The late train",
            "Mark was travelling by train to an important meeting in Edinburgh. The train stopped in a field for an hour " +
            "because a tree had fallen on the tracks. Mark phoned his boss and apologised. " +
            "The meeting was moved to the next day, and he spent the evening sightseeing in the old town.",
            listOf("Mark", "train", "meeting", "Edinburgh", "tree", "tracks", "boss", "next day", "old town")),
        Story("A dog in the park",
            "During a walk in the park, Sophie noticed a small dog without a collar. The dog was hungry and frightened. " +
            "Sophie gave it a piece of her roll and took it to the vet. " +
            "It turned out the dog had a microchip, and an hour later its happy owner came to collect it.",
            listOf("park", "Sophie", "dog", "collar", "hungry", "roll", "vet", "chip", "owner")),
        Story("The new bike",
            "Jack got a new red bike for his birthday. The next day he rode it to the lake. " +
            "On the way he got a flat tyre, but an older man who repaired bikes in his garage helped him. " +
            "Jack promised to come and help him in the summer holidays.",
            listOf("Jack", "birthday", "red", "bike", "lake", "flat", "garage", "summer", "help")),
        Story("Grandma's garden",
            "Every year Grandma Helen plants tomatoes, cucumbers and beans in her garden. This summer was very dry, " +
            "so her granddaughters watered the beds every evening. By the end of August they had picked so many tomatoes " +
            "that Grandma made a dozen jars of tomato sauce from them.",
            listOf("Helen", "garden", "tomatoes", "cucumbers", "dry", "granddaughters", "watered", "August", "jars")),
        Story("The school concert",
            "There was a concert at the music school. Olivia was supposed to play the violin, but she was very nervous. " +
            "Her teacher told her to look at her parents. " +
            "Olivia played beautifully, and the audience applauded for a long time.",
            listOf("school", "concert", "Olivia", "violin", "nervous", "teacher", "parents", "applauded"))
    )

    val OPENING_TOPICS = listOf("Your first trip on your own", "The day something broke at the worst possible moment",
        "The funniest blunder you remember", "Your first day at a new job or school",
        "A meeting that changed your day", "The strangest place you have ever spent the night",
        "A moment when you were really cold", "A family celebration people still talk about",
        "You got lost in a strange place", "A present you didn't expect")
    val BORING_OPENERS = listOf("hello", "good morning", "my name is", "i'd like to", "i would like", "i'm going to tell",
        "thank you", "today i", "my story", "so um", "well so", "let me start", "i want to tell")
    val SCENE_STARTERS = listOf("when", "once", "one", "it", "last", "in", "on", "at", "years", "there", "standing", "sitting",
        "walking", "driving", "that", "morning", "night", "yesterday", "suddenly", "the")

    val SENSES_TOPICS = listOf("Describe your favourite morning from childhood.", "Describe a Saturday market.",
        "Describe Christmas Eve in the home you grew up in.", "Describe a summer thunderstorm.", "Describe a bakery early in the morning.",
        "Describe a day at the seaside or by a lake.", "Describe a walk in the woods in autumn.", "Describe your grandmother's kitchen.",
        "Describe a winter evening at home.", "Describe a station or bus stop at rush hour.")
    val SENSES = listOf(
        Sense("sight", "👁", listOf("see", "saw", "seen", "look", "watch", "bright", "dark", "colour", "color", "red", "green", "blue",
            "yellow", "white", "black", "grey", "gray", "gold", "shin", "glow", "sparkl", "light", "glitter", "golden")),
        Sense("hearing", "👂", listOf("hear", "heard", "sound", "noise", "nois", "loud", "quiet", "silen", "voice", "sing", "song",
            "ring", "bell", "music", "whisper", "shout", "crack", "rustl", "buzz", "bang", "creak", "click", "chirp", "hum")),
        Sense("smell", "👃", listOf("smell", "scent", "fragran", "aroma", "stink", "stank", "perfum", "sniff", "whiff", "odour", "odor")),
        Sense("taste", "👅", listOf("tast", "sweet", "salt", "sour", "bitter", "delicious", "crunch", "crisp", "juic", "spic", "yumm",
            "savour", "savor", "flavour", "flavor")),
        Sense("touch", "✋", listOf("touch", "felt", "feel", "warm", "cold", "hot", "soft", "hard", "smooth", "rough", "wet", "dry",
            "cool", "icy", "sticky", "fluff", "prick", "sharp", "damp", "itch", "scratch", "freez", "chill"))
    )

    val SMALL_TALK_PROMPTS = listOf("Did you see the match last night?", "Do you have an allotment? I see you've got seeds.",
        "What a lovely dog! Have you had him long?", "Something smells delicious – are you cooking something nice?",
        "Lovely scarf – did you knit it yourself?", "Is this your first time at this class too?",
        "Cold today, isn't it?", "This traffic again…", "Everything has got so expensive!",
        "Have you been waiting long for the bus?", "Your garden looks lovely.", "Did you see they've dug up the street?",
        "This is the third day of rain.", "So crowded in this shop!", "First time here?",
        "Beautiful dog! What's his name?", "Finally Friday!", "Did you hear they're opening a new park?",
        "What sunshine today!", "Are you here for the doctor too?", "Time flies, it's December already.",
        "Where to? Nice day for a drive.", "So, the usual – short at the sides?",
        "Which floor? This lift is especially slow today.", "Have you been waiting long? They called me for ten o'clock.",
        "Are you here for concert tickets too?", "Excuse me, is this seat free?",
        "The coffee smells good here – do you come here often?", "Do you know if this queue is for till number two?")
    val QUESTION_WORDS = setOf("how", "what", "where", "when", "why", "which", "who", "whom", "whose",
        "what's", "how's", "where's", "who's", "when's", "why's")
    val OPEN_STARTERS = QUESTION_WORDS + setOf("tell", "describe", "explain", "imagine", "talk")

    val OPEN_QUESTIONS = listOf(
        OpenQ("Did you have a good weekend?", "What was the best thing about your weekend?"),
        OpenQ("Are you from around here?", "What do you remember most about the place where you grew up?"),
        OpenQ("Do you work?", "How did you come to choose that kind of work?"),
        OpenQ("Did you enjoy the meal?", "What did you like most about the dinner?"),
        OpenQ("Was the trip good?", "What surprised you most on that trip?"),
        OpenQ("Do you like reading?", "What book has gripped you recently, and why?"),
        OpenQ("Are you feeling well?", "How are you feeling today – what gives you energy today?"),
        OpenQ("Have you lived here long?", "How has this area changed since you moved here?"),
        OpenQ("Do you have any hobbies?", "What do you like doing when nobody needs anything from you?"),
        OpenQ("Have you ever been to the seaside?", "Which place by the water do you remember most fondly?"),
        OpenQ("Is everything all right?", "What's on your mind today?"),
        OpenQ("Have you seen that film?", "What film has stuck in your mind recently?")
    )

    val COMPLAINTS = listOf(
        "I've been waiting here for half an hour and nobody is helping me! This is outrageous!",
        "You've left the kitchen in a mess again! How many times do I have to tell you?",
        "Your dog was barking all night again! Nobody can sleep!",
        "I ordered this two weeks ago and it still hasn't arrived!",
        "You've taken my parking space! Who do you think you are?",
        "This queue isn't moving at all! Is anybody actually working here?",
        "You promised you'd call, and of course you didn't!",
        "Water is dripping from your flat onto my ceiling again!",
        "This thing broke after a week! I want my money back!",
        "Why didn't anyone tell me it was closed today?")
    val CALM_STEPS = listOf("I understand – name their feelings", "Let me check I've got it right – repeat it in your own words",
        "Calmly explain why it is so", "Offer a choice or a solution")
    val HOT_PHRASES = listOf("calm down", "relax", "those are the rules", "rules are rules", "not my problem", "not my job",
        "what do you want me to do", "you don't understand", "what's your problem", "i won't repeat", "for your own good",
        "you always", "you never", "same old")
    val CALM_GOOD = listOf("i understand", "i see", "i get it", "let me make sure", "i suggest", "we can", "i can", "i'm sorry",
        "sorry", "let's")

    // In English the forms are the same – HTopic keeps the Polish case structure.
    val HUMOR_TOPICS = listOf("traffic jams", "Mondays", "vacuuming", "the alarm clock", "supermarket shopping",
        "the weather forecast", "cooking", "queues", "cleaning", "smartphones", "home renovation",
        "getting up early", "laundry", "exercise", "winter", "mosquitoes", "diets", "birthdays").map { HTopic(it, it, it) }

    val JOKES = listOf(
        Joke("They say sport is good for your health. That's why I watch it every day on", "television."),
        Joke("I decided to start a diet on Monday. I just haven't decided which", "Monday."),
        Joke("My cat has a very simple daily plan: breakfast, a nap and", "a second nap."),
        Joke("I bought a book about how to stop putting things off. I'll read it", "tomorrow."),
        Joke("My doctor told me to walk more. So now I walk more often", "to the fridge."),
        Joke("My phone knows where I am. Shame it doesn't know where my", "glasses are."),
        Joke("My grandmother says everything used to be better. Even the", "queues."),
        Joke("I joined a gym. I go there regularly – once a month, to", "pay."),
        Joke("Yesterday I cooked dinner without a recipe. The fire brigade came", "without being called."),
        Joke("I always check the weather forecast so I know which umbrella", "I'll forget to take."),
        Joke("My dog knows two commands: sit and", "maybe not."),
        Joke("I tried meditating, but the whole time I was wondering if I was", "doing it right."),
        Joke("I bought an exercise bike. After a year of riding I'm still in the same", "room."),
        Joke("They say laughter is the best medicine. So my doctor prescribed me", "a comedy show."),
        Joke("My neighbour borrowed my drill. Now I can't sleep because of his", "renovation."),
        Joke("I set a reminder on my phone so I wouldn't forget things. I only forgot", "the password.")
    )

    val LETTERS = listOf("B", "C", "D", "F", "G", "H", "L", "M", "P", "R", "S", "T")

    val SPAN_SENTENCES: Map<Int, List<String>> = listOf(
        "Cats drink milk.", "It's raining again.", "The sun is hot.", "Birds sing loudly.",
        "Our dog loves long walks.", "Mum is baking a cake.", "The children play football.", "Grandpa reads the paper.",
        "On Saturday we go shopping.", "My brother plays an old guitar.", "The dog barks at the postman.", "Tomorrow we're going to the seaside.",
        "There is a vase on the table.", "We are going to the cinema tonight.",
        "Grandma made apple pie for lunch today.", "The children are building a sandcastle on the beach.",
        "My neighbour is fixing an old bike in his garage.", "I bought fresh bread at the bakery this morning.",
        "We always drink tea with lemon after dinner.", "The train to London leaves at seven in the morning.",
        "Every morning Grandpa walks the dog in the park.", "There are three jars of jam on the kitchen shelf.",
        "My sister lives in a small house by the lake.", "Apple trees, pear trees and plum trees grow behind the house.",
        "Every Sunday the whole family meets for a big lunch together.", "When it started to rain, everyone hid under the old tree.",
        "The doctor said I should walk more and drink more water.", "Our cat likes to sleep on the windowsill when the sun shines.",
        "Last night our neighbour brought us a plate of warm doughnuts with jam.", "At the market I bought tomatoes, cucumbers, radishes and fresh chives.",
        "If the weather is nice tomorrow, we will cycle to the woods for mushrooms.", "My grandson learned to ride a bike during the summer holidays with us.",
        "At the library on the corner you can borrow books, newspapers and films.", "Before you leave the house, check that the windows and doors are closed.",
        "For Grandma's birthday we baked a big chocolate cake with strawberries and cream.", "Every morning our neighbour takes his dog for a long walk along the river.",
        "Last week we bought a new fridge because the old one stopped cooling properly.", "When I was little, I spent every summer with my grandparents in the country.",
        "Please buy milk, bread, butter, cheese and a few apples at the shop.", "Mum phoned to say she will come by train on Saturday and stay a week."
    ).groupBy { it.split(" ").size }

    val SERIES = listOf(
        Series("Name the days of the week, starting with Monday.", "monday tuesday wednesday thursday friday saturday sunday"),
        Series("Name the months, starting with January.", "january february march april may june july august september october november december"),
        Series("Count from one to twenty.", "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty"),
        Series("Count backwards from twenty to one.", "twenty nineteen eighteen seventeen sixteen fifteen fourteen thirteen twelve eleven ten nine eight seven six five four three two one"),
        Series("Count in tens to a hundred.", "ten twenty thirty forty fifty sixty seventy eighty ninety one hundred"),
        Series("Name the seasons, starting with spring.", "spring summer autumn winter"),
        Series("Name the days of the week backwards from Sunday.", "sunday saturday friday thursday wednesday tuesday monday"),
        Series("Too many cooks…", "spoil the broth", true),
        Series("Don't count your chickens…", "before they hatch", true),
        Series("The early bird…", "catches the worm", true),
        Series("A bird in the hand…", "is worth two in the bush", true),
        Series("Better late…", "than never", true),
        Series("Actions speak…", "louder than words", true),
        Series("Don't look a gift horse…", "in the mouth", true),
        Series("Every cloud…", "has a silver lining", true),
        Series("A friend in need…", "is a friend indeed", true),
        Series("Practice…", "makes perfect", true),
        Series("Speech is silver…", "silence is golden", true),
        Series("Rome wasn't built…", "in a day", true),
        Series("You've made your bed…", "now lie in it", true),
        Series("Where there's a will…", "there's a way", true),
        Series("There's no place…", "like home", true),
        Series("Birds of a feather…", "flock together", true),
        Series("An apple a day…", "keeps the doctor away", true),
        Series("Look before…", "you leap", true),
        Series("All's well…", "that ends well", true),
        Series("Easy come…", "easy go", true),
        Series("When in Rome…", "do as the Romans do", true)
    )
}
