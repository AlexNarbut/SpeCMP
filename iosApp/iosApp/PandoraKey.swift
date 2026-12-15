#if GIGA_EDGE_LAB
import Foundation
import Security

enum PandoraKey {
    private static let item: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "ru.alarmtrade.specialist.debug.pandora",
        kSecAttrAccount as String: "voice-lab",
        kSecAttrSynchronizable as String: false
    ]

    static func read() -> Data? {
        var query = item
        query[kSecReturnData as String] = true
        var value: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &value) == errSecSuccess else { return nil }
        return value as? Data
    }

    private static func save(_ data: Data) -> Bool {
        let fields: [String: Any] = [
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        ]
        let status = SecItemUpdate(item as CFDictionary, fields as CFDictionary)
        if status == errSecItemNotFound {
            let entry = item.merging(fields) { _, value in value }
            guard SecItemAdd(entry as CFDictionary, nil) == errSecSuccess else { return false }
        } else if status != errSecSuccess {
            return false
        }
        return read() == data
    }

    static func provisionIfRequested() {
        guard let value = ProcessInfo.processInfo.environment["SPECMP_PANDORA_PAIR"],
              let id = UUID(uuidString: value) else { return }
        DispatchQueue.global(qos: .userInitiated).async {
            let base = FileManager.default.temporaryDirectory.appendingPathComponent(id.uuidString)
            let success = receive(at: base)
            let status = base.appendingPathExtension("status")
            try? Data((success ? "saved" : "failed").utf8).write(to: status, options: .atomic)
        }
    }

    private static func receive(at base: URL) -> Bool {
        let pub = base.appendingPathExtension("pub")
        let box = base.appendingPathExtension("box")
        defer {
            try? FileManager.default.removeItem(at: pub)
            try? FileManager.default.removeItem(at: box)
        }
        // Only a one-time public key and its encrypted envelope cross the app container.
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeECSECPrimeRandom,
            kSecAttrKeySizeInBits as String: 256
        ]
        guard let key = SecKeyCreateRandomKey(attributes as CFDictionary, nil),
              let publicKey = SecKeyCopyPublicKey(key),
              let data = SecKeyCopyExternalRepresentation(publicKey, nil) as Data? else { return false }
        do {
            try data.write(to: pub, options: [.atomic, .completeFileProtection])
        } catch { return false }
        let deadline = ProcessInfo.processInfo.systemUptime + 90
        while ProcessInfo.processInfo.systemUptime < deadline {
            if let cipher = try? Data(contentsOf: box), cipher.count <= 8192,
               let token = SecKeyCreateDecryptedData(key, .eciesEncryptionStandardX963SHA256AESGCM,
                                                     cipher as CFData, nil) as Data?, !token.isEmpty {
                return save(token)
            }
            Thread.sleep(forTimeInterval: 0.2)
        }
        return false
    }
}
#endif
