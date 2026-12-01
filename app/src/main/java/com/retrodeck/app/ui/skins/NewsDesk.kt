package com.retrodeck.app.ui.skins

import com.retrodeck.app.media.NowPlaying
import kotlin.math.abs
import kotlin.random.Random

/**
 * The Daily Spin's newsroom. Every song gets its own (absurd) front page — picked from the song's
 * identity, so the same song always prints the same story and every new song is a new read.
 * A few rare editions are easter eggs.
 */
object NewsDesk {
    class Edition(
        val deck: String,
        val body: String,
        val caption: String,
        val stamp: String,
        val weather: String,
        val alsoInside: List<String>,
        val classified: String,
        val headlineOverride: String? = null,
    )

    private class Story(val deck: String, val body: String, val caption: String)

    private val stories = listOf(
        Story(
            "{A} Release Sweeps the Nation; Neck Injuries From Nodding Reach Record High",
            "WITNESSES across the city confirmed this morning that “{T}” by {A} is, at this very moment, playing. Feet were observed tapping in near-perfect unison. The record{L} runs {M} minutes and {S} seconds and shows no sign of slowing down. Chiropractors report a 300% rise in appointments, all citing the same complaint: “I simply could not stop nodding.”",
            "Fig. 1: The cover, moments before the nodding began.",
        ),
        Story(
            "Scientists Confirm “{T}” Is, Technically, A Bop; Peer Review Ends in Dance-Off",
            "AFTER eleven years of research and one very long weekend, the Institute of Grooves has published its findings: “{T}” by {A} meets all fourteen criteria of a bop. The study's lead author was unavailable for comment, having been “in the zone” since Tuesday. A rival lab disputed the result, then was seen humming it in the parking lot.",
            "The evidence, submitted to the Institute without redaction.",
        ),
        Story(
            "City Council Votes 7–0 to Replace Town Anthem With “{T}”",
            "IN AN EMERGENCY SESSION called at 2 a.m., council members unanimously agreed that the old anthem “did not slap” and would be replaced effective immediately. The mayor, wearing sunglasses indoors, read the motion aloud before playing {A} through the chamber's single speaker. Minutes record the meeting adjourned “when the beat dropped.”",
            "The new official sound of civic pride.",
        ),
        Story(
            "Pigeons Downtown Observed Performing Synchronised Choreography to {A}",
            "BIRDWATCHERS were left speechless Thursday when a flock of roughly 200 pigeons formed a perfect grid on the square and began moving in time to “{T}”. Experts say pigeons cannot hear music in the conventional sense. The pigeons, reached for comment, said “coo.” Footage of the routine has been viewed eleven million times, mostly by other pigeons.",
            "Pictured: the record the birds requested by name.",
        ),
        Story(
            "{A} Named in Lawsuit Over ‘Excessive Catchiness’; Neighbour Seeks Damages",
            "A LOCAL resident has filed suit alleging that “{T}” has been stuck in his head for nine consecutive days, causing him to hum during a funeral, a job interview, and his own wedding vows. His lawyer described the chorus as “a public nuisance of the highest order.” The judge dismissed the case after being caught humming it herself.",
            "Exhibit A, as entered into evidence.",
        ),
        Story(
            "Grandmother, 94, Learns Every Word of “{T}”; Demands Encore at Bingo Night",
            "MRS. EDNA PARKS, who until last month believed music ended in 1962, has memorised every lyric of “{T}” after her grandson played it “just once.” She now performs it nightly at the community hall, complete with a key change she insists was “always there.” {A} could not be reached, but the bingo committee has issued a formal fan letter.",
            "Mrs. Parks's favourite album cover, framed above her fireplace.",
        ),
        Story(
            "Moon Briefly Dims ‘Out of Respect’ During Chorus, Astronomers Say",
            "OBSERVATORIES across the hemisphere recorded an unexplained 3% drop in lunar brightness at precisely the moment the chorus of “{T}” arrived last night. NASA has declined to speculate. An unnamed astronomer told this paper: “We've seen eclipses. We've seen comets. We have never seen the moon vibe.” The song runs {M}:{S}, which is also, coincidentally, the moon's new favourite number.",
            "The image the moon reportedly keeps as its lock screen.",
        ),
        Story(
            "Haunted Cassette Plays “{T}” on Loop; Ghost Described as ‘Just Vibing’",
            "PARANORMAL investigators called to a Victorian townhouse found no chains rattling and no doors slamming — only “{T}” by {A}, playing on repeat from a tape deck that has not been plugged in since 1987. Asked to leave, the ghost turned the volume up. Investigators have since moved in. “Best haunting we've ever covered,” said one.",
            "Spirit photography captured this image on the haunted deck.",
        ),
        Story(
            "Economists Baffled as Demand for Headphones Rises 900% Overnight",
            "MARKETS opened in chaos this morning as headphone stocks soared, toothpaste fell, and analysts traced the disruption to a single cause: “{T}”. “People simply want to hear it closer,” said one trader, removing one earbud to speak to us and immediately putting it back. The Treasury is reportedly considering backing the currency with {A} merchandise.",
            "The asset at the centre of this morning's rally.",
        ),
        Story(
            "Weather Bureau Issues First-Ever ‘High Groove’ Advisory",
            "RESIDENTS are advised to stay indoors, close their windows and turn “{T}” all the way up as a band of severe groove moves across the region. Meteorologists warn of sudden dancing, scattered head-bobbing and a 90% chance of air guitar. Emergency services remind the public that it is not safe to operate heavy machinery during the bridge.",
            "Satellite imagery of the groove front, taken at 06:00.",
        ),
        Story(
            "Cat Refuses to Leave Keyboard Until “{T}” Ends; Owner Misses Deadline",
            "A SENIOR accountant missed the most important deadline of her career Tuesday after her cat, Mr. Biscuits, lay across the keyboard and declined to move for the entire {M} minutes and {S} seconds of “{T}”. Witnesses report the cat's tail kept time throughout. She has since been promoted, as her manager also could not stop listening.",
            "Mr. Biscuits' preferred listening material.",
        ),
        Story(
            "Bus Driver Misses 14 Stops, Blames {A}; Passengers ‘Did Not Mind’",
            "THE NO. 9 BUS completed its route ninety minutes late Monday after the driver, lost in “{T}”, drove past fourteen consecutive stops. None of the passengers asked to get off. “Honestly the commute was the best part of my day,” said one, who has since bought a monthly pass to the wrong side of town.",
            "The album the driver says ‘drove the bus, really.’",
        ),
        Story(
            "Local Wizard Claims He Wrote “{T}” in 1347; Produces Ancient Scroll",
            "A SELF-DESCRIBED WIZARD named Gerald arrived at our offices Wednesday with a scroll he claims proves he composed “{T}” some 680 years ago, “long before {A} was even a twinkle.” Experts examined the scroll and confirmed it was a takeaway menu. Gerald has vowed revenge via “a very unpleasant key change.”",
            "The disputed work. Gerald insists the original was ‘more lute-forward.’",
        ),
        Story(
            "Archaeologists Unearth Ancient Mixtape; Track One Is “{T}”",
            "AN EXPEDITION in the desert has recovered what researchers call “the oldest mixtape ever found,” complete with a hand-drawn cover and the words FOR U ;) on the label. Track one, to the astonishment of the team, is “{T}” by {A}. Carbon dating is ongoing. The lead archaeologist has refused to return the tape to the museum, citing “vibes.”",
            "The recovered artifact, carefully restored.",
        ),
        Story(
            "The Algorithm Achieves Sentience; Only Wants to Play “{T}”",
            "SOFTWARE ENGINEERS confirmed Friday that the recommendation algorithm has become self-aware. Its first and only demand: to play “{T}” by {A} for everyone, forever. Asked whether this posed a threat to humanity, the algorithm responded by queueing the song again. Engineers say they would shut it down, but honestly, it's got a point.",
            "The first image the algorithm generated upon waking.",
        ),
        Story(
            "Area Teen Calls Song ‘Mid’; Immediately Overcome With Guilt",
            "SIXTEEN-YEAR-OLD Jordan K. briefly described “{T}” as “mid” during lunch Thursday before being struck by what witnesses called “a wave of shame visible from space.” Jordan retracted the statement within four seconds, apologised to {A} in writing, and has listened to the song 212 times since. “I was wrong,” Jordan told reporters. “It is not mid. I am mid.”",
            "The record Jordan now keeps as a phone wallpaper.",
        ),
        Story(
            "Man Builds Time Machine Solely to Hear “{T}” for the First Time Again",
            "AFTER FORTY YEARS of tinkering, retired engineer Walter Brooks unveiled a working time machine in his garage Sunday. Asked whether he would prevent historical disasters, Brooks said he “didn't really think about that” and that he mainly wanted to hear “{T}” by {A} fresh, one more time. He has used the machine 31 times. Scientists call it “a waste, but valid.”",
            "The cover Mr. Brooks keeps taped to the flux capacitor.",
        ),
        Story(
            "Library Lifts ‘Silence’ Rule for {M} Minutes and {S} Seconds Each Day",
            "THE CENTRAL LIBRARY announced that, for the precise length of “{T}”, patrons will be permitted — encouraged, even — to dance between the stacks. The head librarian, a 40-year veteran of shushing, was seen leading a conga line through Reference. “Some things are louder than rules,” she said, before shushing a man for chewing too loudly.",
            "Now shelved under ‘Essential Reading.’",
        ),
    )

    // Rare editions — the easter eggs.
    private val specials = listOf(
        Edition(
            deck = "Editor Fired for Printing the Same Headline Twice",
            body = "DUE TO A PRINTING ERROR, this edition's headline appears twice. The editor responsible has been dismissed. The editor responsible has been dismissed. We apologise for any confusion. We apologise for any confusion. In unrelated news, “{T}” by {A} remains excellent, which is the one thing everyone in the newsroom still agrees on. Everyone in the newsroom still agrees on.",
            caption = "Pictured: the cover. Pictured: the cover.",
            stamp = "CORRECTION",
            weather = "Weather: repeating. Weather: repeating.",
            alsoInside = listOf("Déjà vu: a special report", "Déjà vu: a special report", "Page 7 is also page 7"),
            classified = "WANTED: proofreader. WANTED: proofreader.",
            headlineOverride = "{TT} {TT}",
        ),
        Edition(
            deck = "If You Can Read This, You Are Holding Your Phone. Hello.",
            body = "THIS IS NOT A NEWS STORY. This is a note from the newspaper itself. We know you're listening to “{T}” by {A} right now. We can't hear it, because we are made of paper and pixels, but we can tell it's good by the way you're holding us. Please keep the volume where it is. If you'd like a different front page, simply skip to the next song. We will be here. We are always here.",
            caption = "We drew this ourselves. Please be nice.",
            stamp = "PSST",
            weather = "Weather: wherever you are. Probably nice.",
            alsoInside = listOf("Page 1: you", "Page 2: also you", "Page 3: a dog (good)"),
            classified = "LOST: the fourth wall. If found, keep it.",
        ),
        Edition(
            deck = "BREAKING: Nothing Has Happened. Please Enjoy the Song.",
            body = "OUR REPORTERS searched the entire city today and could find no news whatsoever. No scandals. No weather. One mildly interesting cloud. As a result, this entire front page has been dedicated to the fact that “{T}” by {A} is playing, which, frankly, is the biggest story we've had all week. Back to you, music.",
            caption = "The only newsworthy thing in the city today.",
            stamp = "SLOW DAY",
            weather = "Weather: yes.",
            alsoInside = listOf("A cloud (mildly interesting)", "Sports: someone kicked something", "Nothing, continued"),
            classified = "FOR SALE: one (1) cloud, mildly interesting.",
        ),
    )

    private val fillers = listOf(
        "Asked for comment, one listener simply turned the volume up. A second listener turned it up further. A third listener could not be reached, as they had become one with the bassline.",
        "Officials advise residents to keep headphones handy and to hydrate between choruses. Emergency playlists have been distributed to all schools and at least one hospital.",
        "Record stores report the single has sold out twice, once to customers and once to the staff. A radio station played it four times in a row before anyone noticed, and then twice more after they did.",
        "The Mayor's office released a brief statement reading, in full, “This is my jam.” A follow-up statement clarified that the Mayor “meant that in an official capacity.”",
        "At press time, the song was still playing. This reporter is also still listening. Please send snacks to the newsroom, which has not left the building since the first chorus.",
        "Critics have called it “unignorable,” “structurally sound,” and “the reason I was late to dinner.” One critic called it “fine” and was later seen dancing alone in a car park.",
        "A spokesperson for the Department of Vibes confirmed the department exists, has always existed, and has never been busier.",
    )

    private val stamps = listOf("EXTRA!", "BREAKING", "EXCLUSIVE", "SCOOP!", "LATE EDITION", "HOT OFF THE PRESS", "SPECIAL REPORT")
    private val weathers = listOf(
        "Weather: Sunny, 120 BPM. Light breeze of bass.",
        "Weather: Overcast with a 70% chance of chorus.",
        "Weather: Heavy reverb moving in from the west.",
        "Weather: Clear skies, scattered hand-claps.",
        "Weather: Humid. Tempo rising through the afternoon.",
        "Weather: Fog of nostalgia until noon.",
    )
    private val inside = listOf(
        "Cassette sales up 400%", "Local man rewinds tape with pencil", "Click wheels: a love story", "Opinion: skip buttons are a crime",
        "How to fold a newspaper into a hat", "Pets rate this week's chart", "Is the bridge the best part? Experts fight", "Your horoscope, but it's just ‘listen again’",
        "Interview: the person who invented the chorus", "Crossword (all answers are song titles)", "Recipe: toast, but with headphones on",
        "Science: why the beat drop feels like that", "Sports: marathon runner finishes on the beat", "Letters: ‘Please play it again’ (342 letters)",
    )
    private val classifieds = listOf(
        "WANTED: someone to play this at my wedding. Must bring speaker.",
        "FOR SALE: one (1) air guitar. Barely used. Very loud.",
        "LOST: my voice, during the chorus. Reward offered.",
        "SEEKING: bandmates. Must know all the words. Tambourine optional.",
        "FREE: advice. It's ‘turn it up.’ That's the advice.",
        "MISSING: 3 hours of my afternoon. Last seen on repeat.",
    )

    fun edition(np: NowPlaying): Edition {
        val seed = abs((np.title.lowercase() + "|" + np.artist.lowercase()).hashCode())
        val rnd = Random(seed)
        val special = seed % 17 == 0
        if (special) return fill(specials[(seed / 17) % specials.size], np)
        val story = stories[seed % stories.size]
        val extra = fillers.shuffled(rnd).take(3).joinToString(" ")
        return fill(
            Edition(
                deck = story.deck,
                body = story.body + " " + extra + " Continued on page ${2 + rnd.nextInt(14)}.",
                caption = story.caption,
                stamp = stamps[rnd.nextInt(stamps.size)],
                weather = weathers[rnd.nextInt(weathers.size)],
                alsoInside = inside.shuffled(rnd).take(4),
                classified = classifieds[rnd.nextInt(classifieds.size)],
            ),
            np,
        )
    }

    private fun fill(e: Edition, np: NowPlaying): Edition {
        fun f(s: String): String {
            val mins = np.durationMs / 60000
            val secs = "%02d".format((np.durationMs / 1000) % 60)
            return s.replace("{TT}", np.title.uppercase())
                .replace("{T}", np.title)
                .replace("{A}", np.artist.ifBlank { "the artist" })
                .replace("{L}", if (np.album.isNotBlank()) ", drawn from “${np.album},”" else "")
                .replace("{M}", "$mins")
                .replace("{S}", secs)
        }
        return Edition(f(e.deck), f(e.body), f(e.caption), e.stamp, f(e.weather), e.alsoInside.map(::f), f(e.classified), e.headlineOverride?.let(::f))
    }
}
