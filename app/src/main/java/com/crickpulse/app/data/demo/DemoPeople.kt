package com.crickpulse.app.data.demo

import com.crickpulse.app.domain.model.*
import kotlin.random.Random

/** Fictional players: real national sides, invented people and numbers. */
object DemoPeople {
    private fun national(id: String, en: String, bn: String, flag: String, t: Int, o: Int, s: Int) =
        Team(id, LText(en, bn), id, flag, true, mapOf(Format.TEST to t, Format.ODI to o, Format.T20 to s))

    private fun club(id: String, en: String, bn: String, flag: String) = Team(id, LText(en, bn), id, flag, false)

    val teams = listOf(
        national("BAN", "Bangladesh", "বাংলাদেশ", "🇧🇩", 78, 94, 229),
        national("IND", "India", "ভারত", "🇮🇳", 118, 121, 268),
        national("PAK", "Pakistan", "পাকিস্তান", "🇵🇰", 87, 106, 244),
        national("AUS", "Australia", "অস্ট্রেলিয়া", "🇦🇺", 124, 112, 258),
        national("ENG", "England", "ইংল্যান্ড", "🏴\uDB40\uDC67\uDB40\uDC62\uDB40\uDC65\uDB40\uDC6E\uDB40\uDC67\uDB40\uDC7F", 108, 95, 254),
        national("NZ", "New Zealand", "নিউজিল্যান্ড", "🇳🇿", 101, 109, 248),
        national("SA", "South Africa", "দক্ষিণ আফ্রিকা", "🇿🇦", 112, 104, 241),
        national("SL", "Sri Lanka", "শ্রীলঙ্কা", "🇱🇰", 90, 99, 232),
        national("AFG", "Afghanistan", "আফগানিস্তান", "🇦🇫", 52, 91, 236),
        club("PAD", "Padma Strikers", "পদ্মা স্ট্রাইকার্স", "🔵"),
        club("MEG", "Meghna Kings", "মেঘনা কিংস", "🟣"),
        club("SUR", "Surma Royals", "সুরমা রয়্যালস", "🟠"),
        club("KAR", "Karnaphuli Waves", "কর্ণফুলী ওয়েভস", "🟢"),
        club("NOR", "North Division", "উত্তর বিভাগ", "🔴"),
        club("STH", "South Division", "দক্ষিণ বিভাগ", "🟡")
    )

    private val names = mapOf(
        "BAN" to "Arif Hasan:আরিফ হাসান,Nayeem Karim:নাঈম করিম,Tanvir Alam:তানভীর আলম,Rakib Chowdhury:রাকিব চৌধুরী,Sabbir Noor:সাব্বির নূর,Mehedi Sarkar:মেহেদী সরকার,Fahim Reza:ফাহিম রেজা,Imran Kabir:ইমরান কবির,Shakil Ahmed:শাকিল আহমেদ,Rubel Mia:রুবেল মিয়া,Jubair Islam:জুবায়ের ইসলাম",
        "IND" to "Aarav Mehta:আরভ মেহতা,Vivaan Rao:ভিভান রাও,Kabir Nair:কবির নায়ার,Ishaan Verma:ঈশান ভার্মা,Rohan Iyer:রোহান আইয়ার,Arjun Bedi:অর্জুন বেদি,Dev Malhotra:দেব মালহোত্রা,Nikhil Joshi:নিখিল জোশি,Samar Gill:সমর গিল,Yash Kulkarni:যশ কুলকার্নি,Parth Sethi:পার্থ শেঠি",
        "PAK" to "Hamza Qureshi:হামজা কুরেশি,Bilal Sheikh:বিলাল শেখ,Usman Tariq:উসমান তারিক,Saad Mirza:সাদ মির্জা,Daniyal Butt:দানিয়াল বাট,Faizan Malik:ফাইজান মালিক,Zain Abbasi:জাইন আব্বাসি,Talha Javed:তালহা জাভেদ,Ahsan Raza:আহসান রাজা,Moiz Khan:মুইজ খান,Arham Siddiqui:আরহাম সিদ্দিকী",
        "AUS" to "Jack Wilder:জ্যাক ওয়াইল্ডার,Liam Harcourt:লিয়াম হারকোর্ট,Cooper Blake:কুপার ব্লেক,Mason Reid:মেসন রিড,Ethan Cole:ইথান কোল,Noah Sutter:নোয়া সাটার,Riley Dunn:রাইলি ডান,Lachlan Frost:ল্যাকলান ফ্রস্ট,Hamish Kerr:হ্যামিশ কার,Angus Pike:অ্যাঙ্গাস পাইক,Declan Shaw:ডেকলান শ",
        "ENG" to "Oliver Ashby:অলিভার অ্যাশবি,Harry Winslow:হ্যারি উইন্সলো,George Penn:জর্জ পেন,Alfie Croft:অ্যালফি ক্রফট,Freddie Lane:ফ্রেডি লেন,Archie Holt:আর্চি হোল্ট,Theo Marsh:থিও মার্শ,Louis Birch:লুইস বার্চ,Oscar Vale:অস্কার ভেল,Jasper Thorne:জ্যাসপার থর্ন,Henry Locke:হেনরি লক",
        "NZ" to "Finn Calder:ফিন কল্ডার,Tane Rowe:তানে রো,Caleb Moss:কেলেব মস,Hunter Bray:হান্টার ব্রে,Beau Lockwood:বো লকউড,Nico Hart:নিকো হার্ট,Levi Stone:লেভি স্টোন,Ari Fenton:অ্যারি ফেন্টন,Max Ridley:ম্যাক্স রিডলি,Kauri Bell:কাউরি বেল,Jonah Price:জোনা প্রাইস",
        "SA" to "Ruan Botha:রুয়ান বোথা,Sipho Dlamini:সিফো দলামিনি,Wian Kruger:ভিয়ান ক্রুগার,Lwazi Ndlovu:লোয়াজি এনডলোভু,Dewald Nel:ডেওয়াল্ড নেল,Andile Mokoena:আন্দিলে মোকোয়েনা,Christo Venter:ক্রিস্টো ভেন্টার,Thabo Khumalo:থাবো খুমালো,Jandre Smit:ইয়ান্দ্রে স্মিট,Kagiso Molefe:কাগিসো মোলেফে,Ruben Fourie:রুবেন ফুরি",
        "SL" to "Kavindu Perera:কবিন্দু পেরেরা,Nuwan Silva:নুয়ান সিলভা,Sahan Fernando:সাহান ফার্নান্দো,Dinuk Jayasena:দিনুক জয়সেনা,Ravindu Peiris:রবিন্দু পিরিস,Tharusha Bandara:থারুশা বান্দারা,Isuru Gamage:ইসুরু গামাগে,Lahiru Senanayake:লাহিরু সেনানায়েকে,Chamod Wickrama:চামোদ বিক্রমা,Pasindu Alwis:পাসিন্দু আলউইস,Minod Rathne:মিনোদ রত্নে",
        "AFG" to "Farid Noori:ফরিদ নূরী,Jawad Safi:জাওয়াদ সাফি,Mirwais Zadran:মিরওয়াইস জাদরান,Sediq Wardak:সেদিক ওয়ার্দাক,Hashmat Omari:হাশমত ওমরি,Nasir Shinwari:নাসির শিনওয়ারি,Ahmad Stanikzai:আহমাদ স্তানিকজাই,Yama Hotak:ইয়ামা হোতাক,Bashir Ahmadzai:বশির আহমাদজাই,Khalid Mangal:খালিদ মঙ্গল,Rahim Kakar:রহিম কাকার"
    )

    private val firstNames = ("Adil:আদিল,Borhan:বোরহান,Ehsan:এহসান,Galib:গালিব,Jamil:জামিল,Labib:লাবিব," +
        "Mahin:মাহিন,Nabil:নাবিল,Rafi:রাফি,Sami:সামি,Tahsin:তাহসিন").split(",")
    private val lastNames = "Bhuiyan:ভূঁইয়া,Talukdar:তালুকদার,Mridha:মৃধা,Howlader:হাওলাদার,Pramanik:প্রামাণিক,Akanda:আকন্দ".split(",")

    private val clubNames: Map<String, String> = listOf("PAD", "MEG", "SUR", "KAR", "NOR", "STH")
        .mapIndexed { club, id ->
            id to List(11) { i ->
                val (firstEn, firstBn) = firstNames[(i + club * 2) % firstNames.size].split(":")
                val (lastEn, lastBn) = lastNames[club].split(":")
                "$firstEn $lastEn:$firstBn $lastBn"
            }.joinToString(",")
        }.toMap()

    val players: List<Player> = (names + clubNames).flatMap { (teamId, list) ->
        list.split(",").mapIndexed { i, entry ->
            val (en, bn) = entry.split(":")
            val r = Random(teamId.hashCode() * 31 + i)
            val role = when (i) { 4 -> Role.KEEPER; 5, 6, 7 -> Role.ALL_ROUNDER; 8, 9, 10 -> Role.BOWLER; else -> Role.BATTER }
            val bowls = role == Role.ALL_ROUNDER || role == Role.BOWLER
            val goodBat = role != Role.BOWLER
            val matches = r.nextInt(25, 140)
            val average = if (goodBat) r.nextInt(2400, 5200) / 100.0 else r.nextInt(800, 2000) / 100.0
            val style = if (!bowls) BowlStyle.NONE else listOf(
                BowlStyle.PACE, BowlStyle.LEFT_PACE, BowlStyle.OFF_SPIN, BowlStyle.LEG_SPIN
            )[r.nextInt(4)]
            Player(
                id = "$teamId-$i",
                teamId = teamId,
                name = LText(en, bn),
                role = role,
                battingStyle = if (r.nextInt(4) == 0) BatStyle.LEFT else BatStyle.RIGHT,
                bowlingStyle = style,
                stats = CareerStats(
                    matches = matches,
                    runs = (matches * average * 0.8).toInt(),
                    average = average,
                    strikeRate = r.nextInt(7500, 15500) / 100.0,
                    sixes = if (goodBat) r.nextInt(10, 130) else r.nextInt(0, 20),
                    wickets = if (bowls) r.nextInt(20, matches * 2) else 0,
                    economy = if (bowls) r.nextInt(450, 850) / 100.0 else 0.0,
                    bestWickets = if (bowls) r.nextInt(3, 7) else 0,
                    bestRuns = if (bowls) r.nextInt(12, 45) else 0,
                    battingRating = if (goodBat) r.nextInt(520, 870) else r.nextInt(100, 320),
                    bowlingRating = if (bowls) r.nextInt(480, 850) else 0
                ),
                recentScores = List(5) { if (goodBat) r.nextInt(0, 96) else r.nextInt(0, 28) }
            )
        }
    }

    fun squad(teamId: String): List<String> = List(11) { "$teamId-$it" }
}
