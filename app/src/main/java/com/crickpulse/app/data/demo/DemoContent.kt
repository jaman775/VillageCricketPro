package com.crickpulse.app.data.demo

import com.crickpulse.app.domain.model.*

object DemoContent {
    private const val DAY = 86_400_000L

    private fun competition(id: String, en: String, bn: String, type: SeriesType, ids: List<String>) = Series(
        id, LText(en, bn), type, ids,
        LText(
            "A fictional demo competition. Fixtures and standings are sample data.",
            "একটি কাল্পনিক ডেমো প্রতিযোগিতা। সূচি ও অবস্থান নমুনা তথ্য।"
        ),
        emptyList()
    )

    val series = listOf(
        competition("asia", "Delta Tri-Nation Cup (Demo)", "ডেল্টা ত্রিদেশীয় কাপ (ডেমো)", SeriesType.INTERNATIONAL, listOf("BAN", "IND", "AFG")),
        competition("tour", "Southern Tour Series (Demo)", "সাউদার্ন ট্যুর সিরিজ (ডেমো)", SeriesType.INTERNATIONAL, listOf("AUS", "ENG", "PAK", "NZ")),
        competition("world", "ICC-style World Challenge (Demo)", "আইসিসি-ধাঁচের বিশ্ব চ্যালেঞ্জ (ডেমো)", SeriesType.ICC,
            listOf("BAN", "IND", "PAK", "AUS", "ENG", "NZ", "SA", "SL", "AFG")),
        competition("league", "Rivers Premier League (Demo)", "রিভারস প্রিমিয়ার লিগ (ডেমো)", SeriesType.LEAGUE, listOf("PAD", "MEG", "SUR", "KAR")),
        competition("dom", "Division Championship (Demo)", "বিভাগীয় চ্যাম্পিয়নশিপ (ডেমো)", SeriesType.DOMESTIC, listOf("NOR", "STH"))
    )

    private fun article(
        id: String, category: NewsCategory, daysAgo: Int, art: ArticleArt, now: Long,
        titleEn: String, titleBn: String, bodyEn: String, bodyBn: String, featured: Boolean = false
    ) = NewsArticle(id, LText(titleEn, titleBn), LText(bodyEn, bodyBn), category, now - daysAgo * DAY, art, featured)

    fun news(now: Long) = listOf(
        article("n1", NewsCategory.BANGLADESH, 0, ArticleArt.STADIUM, now,
            "Demo: Bangladesh sharpen their chasing plans", "ডেমো: রান তাড়ার পরিকল্পনায় শান দিচ্ছে বাংলাদেশ",
            "This is a fictional article. The Bangladesh demo side spent its session on the middle overs, rehearsing how to rotate strike against spin.\n\nCoaches in this sample story want fewer dot balls and calmer finishing.",
            "এটি কাল্পনিক প্রতিবেদন। বাংলাদেশের ডেমো দল মাঝের ওভার নিয়ে অনুশীলন করেছে, স্পিনের বিপক্ষে স্ট্রাইক বদলানোর কৌশল ঝালিয়েছে।\n\nএই নমুনা গল্পে কোচরা চান কম ডট বল ও ঠান্ডা মাথার ফিনিশিং।", true),
        article("n2", NewsCategory.INDIA, 1, ArticleArt.BALL, now,
            "Demo: India test a new-ball pairing", "ডেমো: নতুন বলের জুটি পরখ করছে ভারত",
            "This is a fictional article. India's demo attack tried a left and right arm combination with the new ball.\n\nThe aim in this sample story is early wickets without giving up boundaries.",
            "এটি কাল্পনিক প্রতিবেদন। ভারতের ডেমো দল নতুন বলে ডান ও বাঁহাতি পেসারের জুটি পরখ করেছে।\n\nলক্ষ্য বাউন্ডারি না দিয়ে শুরুতেই উইকেট।"),
        article("n3", NewsCategory.PAKISTAN, 2, ArticleArt.WICKET, now,
            "Demo: Pakistan weigh an extra spinner", "ডেমো: বাড়তি স্পিনার নিয়ে ভাবছে পাকিস্তান",
            "This is a fictional article. A dry surface has Pakistan's demo selectors considering a third slow bowler.\n\nA final call in this story comes after the pitch inspection.",
            "এটি কাল্পনিক প্রতিবেদন। শুকনো উইকেট দেখে পাকিস্তানের ডেমো নির্বাচকরা তৃতীয় স্পিনারের কথা ভাবছেন।\n\nপিচ দেখার পর চূড়ান্ত সিদ্ধান্ত।"),
        article("n4", NewsCategory.INTERNATIONAL, 3, ArticleArt.STADIUM, now,
            "Demo: World Challenge field takes shape", "ডেমো: বিশ্ব চ্যালেঞ্জের দলগুলো চূড়ান্ত",
            "This is a fictional article. Nine national sides feature in the sample World Challenge.\n\nNet run rate is likely to matter in a tightly packed table.",
            "এটি কাল্পনিক প্রতিবেদন। নমুনা বিশ্ব চ্যালেঞ্জে খেলছে নয়টি জাতীয় দল।\n\nঠাসা পয়েন্ট তালিকায় নেট রান রেট গুরুত্বপূর্ণ হতে পারে।", true),
        article("n5", NewsCategory.LEAGUES, 4, ArticleArt.BALL, now,
            "Demo: Rivers League opens with four sides", "ডেমো: চার দল নিয়ে শুরু রিভারস লিগ",
            "This is a fictional article. Padma, Meghna, Surma and Karnaphuli contest the demo league.\n\nEach pair meets once in the sample standings.",
            "এটি কাল্পনিক প্রতিবেদন। ডেমো লিগে লড়ছে পদ্মা, মেঘনা, সুরমা ও কর্ণফুলী।\n\nনমুনা তালিকায় প্রতিটি দল একবার করে মুখোমুখি।")
    )
}
