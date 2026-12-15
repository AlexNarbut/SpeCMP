#if GIGA_EDGE_LAB
import Foundation
import composeApp

final class PandoraClient: NSObject, IosAiRequest, @unchecked Sendable {
    private let request = SPEPandoraRequest()

    func send(body: String, completion: @escaping (AiHttpReply) -> Void) {
        guard let token = PandoraKey.read(), let key = String(data: token, encoding: .utf8), !key.isEmpty else {
            completion(AiHttpReply(status: 401, body: ""))
            return
        }
        DispatchQueue.global(qos: .userInitiated).async { [self] in
            let status = request.send(body: Data(body.utf8), token: key)
            completion(AiHttpReply(status: status, body: request.answerJSON ?? ""))
        }
    }

    func cancel() { request.cancel() }
}
#endif
