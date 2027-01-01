package com.family.kidview.pier

/** A question, a detail a curious player can ask about, and two different ways to help. */
internal data class ChatTopic(
    val question:String, val detail:String,
    val landmark:String, val make:String, val makeReply:String,
    val game:Happening, val host:String, val hostReply:String
)

internal val chatTopics=mapOf(
    Place.HOME to ChatTopic(
        "A little bee keeps landing on my nose. How can we help her find the garden?",
        "She thinks my hat is a flower. I’ve sneezed her off three times!",
        "Sunflower spinner", "Let’s make a flower taller than your hat!",
        "A sunflower that spins! She’ll see it from the treetops.",
        Happening.BUBBLES, "Let’s lead her there with bubbles!",
        "A bubble trail! I’ll bring the biggest wand in the bay."),
    Place.RIDGE to ChatTopic(
        "My youngest skier is scared of the wind. What helped you feel brave?",
        "She can ski backward, but one big WHOOSH and she’s back in the lodge.",
        "Snowflake vane", "Show her which way the wind blows.",
        "A spinning snowflake will tell her when a gust is coming.",
        Happening.KITES, "Let her play with the wind first!",
        "We’ll chase a kite before we try the slope again."),
    Place.STARS to ChatTopic(
        "The moon is hiding and my friends came all this way to see it. Any ideas?",
        "It’s behind a cloud shaped exactly like a potato.",
        "Pocket moon", "We can make our own little moon.",
        "I’ll put it over the door so it’s always a full moon here.",
        Happening.STARS, "Let’s look for shooting stars instead!",
        "Grab a blanket. We can catch the little ones together."),
    Place.WOODS to ChatTopic(
        "A few campers got turned around in the grove. What would you follow home?",
        "They went in circles and waved at the same squirrel four times.",
        "Trail compass", "A compass over the hut!",
        "Good call. I’ll paint a big arrow that points north.",
        Happening.LIGHTS, "I’d follow a trail of lights.",
        "We’ll send up glowing lanterns so everyone can find the path."),
    Place.POST to ChatTopic(
        "I have a letter addressed to ‘A friend’. How do I find the right person?",
        "It says, ‘Thank you for making me laugh on a rainy day.’ No signature!",
        "Heart mailbox", "Give everyone a place to write back.",
        "A heart-shaped mailbox! Anyone who feels like a friend can answer.",
        Happening.KITES, "Fly the message high enough for everyone!",
        "I can tie it to a kite. Will you catch it when it lands?"),
    Place.FARM to ChatTopic(
        "The ducks keep eating my apples! What should I do?",
        "I said ‘Shoo!’ and they brought me a shoe. Just one.",
        "Apple wheel", "Give them a shiny apple to look at.",
        "A giant spinning apple! I bet they’ll try to spin it with their beaks.",
        Happening.DUCKS, "Let’s march them back to the pond.",
        "A parade! I’ll bring the big duck if you round up the little ones."),
    Place.LAKE to ChatTopic(
        "I promised to show the kids what lives under the water. The fish are hiding!",
        "I spotted a tail, but it turned out to be my own bootlace.",
        "Flying fish", "Let’s make a fish that swims in the air.",
        "A fish over the tackle shop! I’ll give it a tail that wiggles.",
        Happening.SHELLS, "What about our little crab friend?",
        "That crab loves hide-and-seek. See if you can spot its shell."),
    Place.FERRY to ChatTopic(
        "Our boat leaves soon and a passenger is homesick. How do we cheer them up?",
        "It’s their first trip. They keep looking back at the shore.",
        "Welcome anchor", "Make a sign to welcome them home.",
        "An anchor by the terminal. They’ll see it on the way back.",
        Happening.BUBBLES, "Give them a bubbly send-off!",
        "Bubble waves! I’ll wave from the dock while you pop them."),
    Place.GARAGE to ChatTopic(
        "The race is over, but the slowest driver is still going. What should we do?",
        "It’s a tiny turtle in a pedal car. That last hill took an hour.",
        "Victory wheel", "Make a trophy for finishing!",
        "A gold wheel for sticking with it. I’ll hang it where everyone can see.",
        Happening.LIGHTS, "Light up the finish line!",
        "We’ll launch lanterns when the turtle rolls in. You’re on lights!"),
    Place.BLOOM to ChatTopic(
        "I want to grow something that makes people stop and smile. What would you pick?",
        "Last year I grew a carrot with two legs. It looked ready to run away.",
        "Daisy clock", "A flower that tells the time!",
        "A daisy clock. We’ll make every hour a good time for flowers.",
        Happening.BUBBLES, "A garden of floating rainbows!",
        "Bubbles above the flowers! Let’s see how many you can pop."),
    Place.KITE to ChatTopic(
        "I’m trying to get a picture of a hare. How do I get it to look my way?",
        "So far I have forty pictures of the back of its fluffy head.",
        "Bunny ears", "Give it a giant bunny friend.",
        "Two big ears over the studio should get a bunny’s attention.",
        Happening.KITES, "Send a bright kite past the camera!",
        "I’ll take the picture when you catch the kite. Ready?"),
    Place.CLOCK to ChatTopic(
        "My little clock bird is tired of singing every hour. What else could tell the time?",
        "It asked for a holiday in a very sleepy ‘cuckoo’.",
        "Little sundial", "Let the sun take a turn.",
        "A sundial! Our bird can nap all afternoon.",
        Happening.STARS, "Let’s count stars instead of hours.",
        "A star watch! I’ll keep count while you catch them."),
    Place.MOTH to ChatTopic(
        "I’d like people to meet my moths without waking them up. How?",
        "They’re asleep under leaves, folded up like little paper planes.",
        "Painted wings", "Let’s make a moth with huge wings.",
        "I’ll paint the spots if you help me make the wings flutter.",
        Happening.LIGHTS, "Invite everyone when the moths wake up.",
        "We’ll launch lanterns to call the neighbors. The moths can come too!"),
    Place.YARD to ChatTopic(
        "I found an empty treasure chest. What belongs inside?",
        "It has a tiny lock and a big muddy paw print on the lid.",
        "Treasure star", "A star we made ourselves!",
        "Better than gold. Let’s display it over the shed for everyone.",
        Happening.SHELLS, "A secret game for the next explorer!",
        "I’ll leave three shells and a clue. Help me test the game?"),
    Place.BEACON to ChatTopic(
        "The ducklings can see my lighthouse, but they can’t see their pond. How can we help?",
        "They’re following my yellow boots everywhere, even up the stairs.",
        "Duck beacon", "Make a little lighthouse just for ducks.",
        "A duck-shaped beacon! I think they’ll like that even more than my boots.",
        Happening.DUCKS, "I’ll walk them home in a line!",
        "A duck parade sounds perfect. The little ones can follow you.")
)
