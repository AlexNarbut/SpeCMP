import Foundation
import Security

let attributes: [String: Any] = [
    kSecAttrKeyType as String: kSecAttrKeyTypeECSECPrimeRandom,
    kSecAttrKeyClass as String: kSecAttrKeyClassPublic,
    kSecAttrKeySizeInBits as String: 256
]
let publicData = try Data(contentsOf: URL(fileURLWithPath: CommandLine.arguments[1]))
guard let key = SecKeyCreateWithData(publicData as CFData, attributes as CFDictionary, nil) else { exit(2) }
var token = FileHandle.standardInput.readDataToEndOfFile()
while token.last == 10 || token.last == 13 { token.removeLast() }
guard !token.isEmpty, token.count <= 4096,
      let wrapped = SecKeyCreateEncryptedData(key, .eciesEncryptionStandardX963SHA256AESGCM,
                                              token as CFData, nil) as Data? else { exit(3) }
try wrapped.write(to: URL(fileURLWithPath: CommandLine.arguments[2]), options: .atomic)
