require "base64"
require "json"
require "net/http"
require "securerandom"
require "uri"

# Клиент «Управления версиями» админки specialist.alarmtrade.ru: те же запросы, что шлёт её веб-фронтенд.
class SpecBackend
  BASE = "https://specialist.alarmtrade.ru/".freeze
  LANGS = { "ru" => 1, "en" => 2 }.freeze
  TOKEN_ERRORS = [2, 5, 10].freeze

  def initialize(login:, password:)
    @login = login
    @password = password
    @client_id = SecureRandom.uuid
    @cookies = {}
  end

  def login!
    auth = "#{Base64.strict_encode64(@login)} #{Base64.strict_encode64(@password)}"
    body = call(:post, "frontend/Users/Login", headers: { "Authorization" => auth }, retry_auth: false)
    raise "Вход в админку спеца не удался: #{body['message'] || body['code']}" unless body["code"].zero?
    self
  end

  def channels
    ok!(call(:get, "frontend/UpdateChannel/List", query: { showAll: true, lang: 1 }), "список каналов")
  end

  def files(channel_id, page_size: 5)
    query = { channelId: channel_id, showAll: true, lang: 1, pageNumber: 1, pageSize: page_size }
    ok!(call(:get, "frontend/UpdateChannel/ListFiles", query: query), "версии канала #{channel_id}")["list"]
  end

  def publish(channel_id:, version:, version_int:, path:, notes:)
    existing = files(channel_id, page_size: 20).find { |f| f["versionInt"].to_s == version_int.to_s }
    raise "В канале #{channel_id} уже есть versionInt #{version_int} (id #{existing['id']})" if existing

    created = ok!(call(:post, "frontend/UpdateChannel/CreateFile",
                       json: { version: version, versionInt: version_int, updateChannelId: channel_id }), "CreateFile")
    raise "CreateFile ответил #{created.inspect}" unless created == true

    # CreateFile возвращает только true: id новой записи берём из списка версий канала.
    record = files(channel_id, page_size: 20).find { |f| f["versionInt"].to_s == version_int.to_s }
    raise "После CreateFile в канале #{channel_id} нет записи versionInt #{version_int}" unless record
    file_id = record["id"]

    File.open(path, "rb") do |io|
      ok!(call(:post, "frontend/Files/UploadUpdateChannelFile",
               form: [["FileId", file_id.to_s], ["Content", io, { filename: File.basename(path) }]]), "загрузка файла")
    end
    notes.each do |lang, text|
      ok!(call(:post, "frontend/UpdateChannel/EditFileDescription",
               form: [["fileId", file_id.to_s], ["description", text], ["lang", LANGS.fetch(lang).to_s]]), "описание #{lang}")
    end
    ok!(call(:post, "frontend/UpdateChannel/SetIsPublished", form: [["Id", file_id.to_s], ["Value", "true"]]), "публикация")
    file_id
  end

  private

  def ok!(body, what)
    raise "#{what}: код #{body['code']} #{body['message']}" unless body["code"].zero?
    body["content"]
  end

  def call(method, path, query: nil, json: nil, form: nil, headers: {}, retry_auth: true)
    uri = URI.join(BASE, path)
    uri.query = URI.encode_www_form(query) if query
    request = method == :get ? Net::HTTP::Get.new(uri) : Net::HTTP::Post.new(uri)
    request["X-Pandora-Specialist-Client-Id"] = @client_id
    request["X-Pandora-Specialist-Client-Type"] = "3"
    request["X-Pandora-Specialist-Lang"] = "ru"
    request["Cookie"] = @cookies.map { |k, v| "#{k}=#{v}" }.join("; ") unless @cookies.empty?
    headers.each { |k, v| request[k] = v }
    if json
      request["Content-Type"] = "application/json"
      request.body = JSON.generate(json)
    elsif form
      request.set_form(form, "multipart/form-data")
    elsif method == :post
      request.body = ""
    end

    response = Net::HTTP.start(uri.host, uri.port, use_ssl: true, read_timeout: 600, write_timeout: 600) { |h| h.request(request) }
    Array(response.get_fields("set-cookie")).each do |c|
      name, value = c.split(";").first.split("=", 2)
      @cookies[name] = value
    end
    raise "#{path}: HTTP #{response.code}" unless response.is_a?(Net::HTTPSuccess)

    body = JSON.parse(response.body)
    if retry_auth && TOKEN_ERRORS.include?(body["code"])
      login!
      return call(method, path, query: query, json: json, form: form, headers: headers, retry_auth: false)
    end
    body
  end
end
