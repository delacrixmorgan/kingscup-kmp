import SwiftUI
import ComposeApp

@main
struct iOSApp: App {

    init() {
        CrashReporting_iosKt.doInitCrashReporting()
        AnalyticsKt.configureAnalytics()
        KoinKt.doInitKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}