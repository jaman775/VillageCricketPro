# CrickPulse

Android cricket score app in Kotlin and Jetpack Compose, running entirely on **fictional demo data**. No API key.

> Build status: this source has **not yet been compiled or run**. It was written where no Android SDK or Gradle was available.

## Build without Android Studio (GitHub Actions)
Push this folder to a GitHub repository (the folder's contents at the repository root). The **Build CrickPulse**
workflow runs the unit tests and builds the APK. Download the `crickpulse-debug` artifact from the run; it also
contains the generated Gradle wrapper files. The workflow itself has not been run yet.

## Build in Android Studio
1. Install a recent Android Studio (JDK 17 or newer, Android SDK 35).
2. Open the `CrickPulse` folder and let Gradle sync (internet needed the first time).
3. Run the `app` configuration on Android 8.0 (API 26) or later.

The Gradle wrapper scripts and JAR are **not included** (they could not be generated without Gradle). Run the
`wrapper` task from the Gradle tool window, then:

    ./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
    ./gradlew test                   # unit tests
    ./gradlew connectedAndroidTest   # UI and storage tests, needs a device or emulator

## Features
- Home, Matches (live, schedule, results, filters), match details with five tabs
- T20, ODI and five-day Tests: super over, follow-on, declaration, draw, no result, days and sessions
- Wides, no-balls with runs, free hit, byes, leg byes, run outs, retired hurt
- Scorecards, commentary, points tables and player match records all derived from the same deliveries
- Series, teams, players, sample rankings, news, search, favorites and bookmarks
- Local notifications: reminder, match start, wicket, result, favorite teams only
- English and Bangla, light/dark/system theme, works offline (no INTERNET permission)

## Scoring rules used
- A no-ball **is** a ball faced by the striker but is not one of the six balls of the over. A wide is neither.
- Strike changes on an odd number of completed runs, and at the end of the over.
- Test sessions are 30 overs each. A follow-on (lead of 200 or more) is always enforced.
- Points: win 2; tie or no result 1. Test matches are not in the table.

## Design notes
- `presentation` -> `domain` <- `data`; manual DI in `di/AppContainer.kt`.
- Demo matches are generated from fixed seeds; only live progress is saved. DataStore and SharedPreferences cover
  all storage, so Room is not used.

## Known limitations
- Schedule dates are relative to the day the app is opened.
- Match alerts fire only while the app is on screen. Reminders are inexact and lost on reboot.
- A returning retired batter only comes back when no one else is left.
- No Duckworth-Lewis-Stern targets, penalty runs or rarer dismissals.
- Player career figures and rankings are independent sample numbers. Team codes stay in Latin letters.
- Privacy policy and terms are drafts.

## Connecting a real API
1. Implement `data/remote/CricketApiService`; keep secret keys on your server.
2. Adapt the DTOs and mappers. `RemoteDataSource` maps only teams and match summaries; scorecards, deliveries,
   squads, players, series and news still need mapping.
3. Swap the source in `di/AppContainer.kt`, add the `INTERNET` permission and poll `repository.refresh()`.
4. For push, add Firebase Cloud Messaging and pass messages to `PushMessageHandler`.

## Project tree
```
.github/workflows/android.yml
.gitignore
app/build.gradle.kts
app/src/androidTest/java/com/crickpulse/app/FavoritesStoreTest.kt
app/src/androidTest/java/com/crickpulse/app/NavigationTest.kt
app/src/main/AndroidManifest.xml
app/src/main/java/com/crickpulse/app/CrickPulseApp.kt
app/src/main/java/com/crickpulse/app/MainActivity.kt
app/src/main/java/com/crickpulse/app/data/demo/DemoContent.kt
app/src/main/java/com/crickpulse/app/data/demo/DemoDataSource.kt
app/src/main/java/com/crickpulse/app/data/demo/DemoPeople.kt
app/src/main/java/com/crickpulse/app/data/demo/MatchEngine.kt
app/src/main/java/com/crickpulse/app/data/local/LocalStores.kt
app/src/main/java/com/crickpulse/app/data/local/UserPreferences.kt
app/src/main/java/com/crickpulse/app/data/model/Dtos.kt
app/src/main/java/com/crickpulse/app/data/remote/CricketApiService.kt
app/src/main/java/com/crickpulse/app/data/remote/DtoMappers.kt
app/src/main/java/com/crickpulse/app/data/remote/RemoteDataSource.kt
app/src/main/java/com/crickpulse/app/data/repository/CricketRepositoryImpl.kt
app/src/main/java/com/crickpulse/app/data/repository/DataSources.kt
app/src/main/java/com/crickpulse/app/di/AppContainer.kt
app/src/main/java/com/crickpulse/app/domain/model/Models.kt
app/src/main/java/com/crickpulse/app/domain/repository/CricketRepository.kt
app/src/main/java/com/crickpulse/app/domain/usecase/PlayerRecordUseCase.kt
app/src/main/java/com/crickpulse/app/domain/usecase/PointsTableUseCase.kt
app/src/main/java/com/crickpulse/app/domain/usecase/RankingsUseCase.kt
app/src/main/java/com/crickpulse/app/domain/usecase/SearchUseCase.kt
app/src/main/java/com/crickpulse/app/presentation/ViewModels.kt
app/src/main/java/com/crickpulse/app/presentation/commentary/Commentary.kt
app/src/main/java/com/crickpulse/app/presentation/components/Components.kt
app/src/main/java/com/crickpulse/app/presentation/home/HomeScreen.kt
app/src/main/java/com/crickpulse/app/presentation/matches/MatchesScreen.kt
app/src/main/java/com/crickpulse/app/presentation/navigation/NavHost.kt
app/src/main/java/com/crickpulse/app/presentation/news/NewsScreens.kt
app/src/main/java/com/crickpulse/app/presentation/players/PlayerScreens.kt
app/src/main/java/com/crickpulse/app/presentation/rankings/RankingsScreen.kt
app/src/main/java/com/crickpulse/app/presentation/scorecard/MatchScreen.kt
app/src/main/java/com/crickpulse/app/presentation/scorecard/Scorecard.kt
app/src/main/java/com/crickpulse/app/presentation/search/SearchScreen.kt
app/src/main/java/com/crickpulse/app/presentation/series/SeriesScreens.kt
app/src/main/java/com/crickpulse/app/presentation/settings/SettingsScreens.kt
app/src/main/java/com/crickpulse/app/presentation/teams/TeamScreens.kt
app/src/main/java/com/crickpulse/app/presentation/theme/Theme.kt
app/src/main/java/com/crickpulse/app/utils/Formatting.kt
app/src/main/java/com/crickpulse/app/utils/MatchEvents.kt
app/src/main/java/com/crickpulse/app/utils/Notifications.kt
app/src/main/res/drawable/art_ball.xml
app/src/main/res/drawable/art_stadium.xml
app/src/main/res/drawable/art_wicket.xml
app/src/main/res/drawable/ic_launcher_foreground.xml
app/src/main/res/drawable/ic_logo.xml
app/src/main/res/drawable/ic_notification.xml
app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
app/src/main/res/values-bn/strings.xml
app/src/main/res/values-night/colors.xml
app/src/main/res/values/colors.xml
app/src/main/res/values/strings.xml
app/src/main/res/values/themes.xml
app/src/main/res/xml/locales_config.xml
app/src/test/java/com/crickpulse/app/AppLogicTest.kt
app/src/test/java/com/crickpulse/app/CricketTests.kt
app/src/test/java/com/crickpulse/app/DemoScenarioTest.kt
app/src/test/java/com/crickpulse/app/ScoringRulesTest.kt
build.gradle.kts
gradle.properties
gradle/wrapper/gradle-wrapper.properties
settings.gradle.kts
```
