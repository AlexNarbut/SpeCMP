import SwiftUI
import composeApp

@main
struct SpeCMPApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                // Прошивка и долгий обмен с блоком идут минутами: автоблокировка приостановила бы приложение.
                .onAppear { UIApplication.shared.isIdleTimerDisabled = true }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        // Версия — из Info.plist (источник для iOS); без неё сборка некорректна.
        let info = Bundle.main.infoDictionary!
        let version = info["CFBundleShortVersionString"] as! String
        let build = Int(info["CFBundleVersion"] as! String)!
        #if GIGA_EDGE_LAB
        PandoraKey.provisionIfRequested()
        let makeAiRequest: (() -> IosAiRequest)? = { PandoraClient() }
        let makeVoiceEngine: (() -> IosVoiceEngine)? = { PhoneVoiceEngine() }
        #else
        let makeAiRequest: (() -> IosAiRequest)? = nil
        let makeVoiceEngine: (() -> IosVoiceEngine)? = nil
        #endif
        #if GIGA_EDGE_TTS && !GIGA_EDGE_LAB
        let makeTts: (() -> IosTtsBridge)? = { PhoneSynthesizer() }
        #else
        let makeTts: (() -> IosTtsBridge)? = nil
        #endif
        return MainViewControllerKt.MainViewController(
            appVersionName: version,
            appVersionCode: Int32(build),
            makeVoiceEngine: makeVoiceEngine,
            makeTts: makeTts,
            makeAiRequest: makeAiRequest
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
    }
}
