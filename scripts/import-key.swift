// One-time migration. Reads legacy JSON from stdin. Never overwrite a Keychain item.
import Foundation
import Security

let data = FileHandle.standardInput.readDataToEndOfFile()
guard let root = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any],
      let config = root["NaqalSettings"] as? [String: Any],
      let key = (config["NAQAL_API_KEY"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines),
      !key.isEmpty, let url = config["url"] as? String, let endpoint = URLComponents(string: url),
      endpoint.scheme == "http", endpoint.user == nil, endpoint.password == nil,
      let host = endpoint.host, ["127.0.0.1", "localhost", "::1", "[::1]"].contains(host) else {
    print("No matching local router credential.")
    exit(1)
}
let account = (host.contains(":") ? "[::1]" : "127.0.0.1") + (endpoint.port.map { ":\($0)" } ?? "")
let query: [String: Any] = [
    kSecClass as String: kSecClassGenericPassword,
    kSecAttrService as String: "com.naqal.desktop.router",
    kSecAttrAccount as String: account,
    kSecAttrSynchronizable as String: false,
    kSecValueData as String: Data(key.utf8)
]
let result = SecItemAdd(query as CFDictionary, nil)
if result == errSecDuplicateItem { print("Existing Keychain item preserved.") }
else if result == errSecSuccess { print("Local router password stored in Keychain.") }
else { print("Keychain import failed (\(result))."); exit(1) }
