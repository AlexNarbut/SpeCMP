#import "VoiceEngine.h"
#include <curl/curl.h>
#include <atomic>
#include <memory>

namespace {
constexpr auto chatURL = "https://ai.pandora.pri/litellm/v1/chat/completions";
constexpr size_t maxReply = 1024 * 1024;

size_t appendReply(char *bytes, size_t size, size_t count, void *context) {
    NSMutableData *reply = (__bridge NSMutableData *)context;
    if (size && count > (maxReply - reply.length) / size) return CURL_WRITEFUNC_ERROR;
    [reply appendBytes:bytes length:size * count];
    return size * count;
}

int interrupted(void *context, curl_off_t, curl_off_t, curl_off_t, curl_off_t) {
    return static_cast<std::atomic<bool> *>(context)->load() ? 1 : 0;
}

int32_t failure(CURLcode code) {
    switch (code) {
        case CURLE_COULDNT_RESOLVE_HOST: return NSURLErrorCannotFindHost;
        case CURLE_SSL_CACERT_BADFILE:
        case CURLE_PEER_FAILED_VERIFICATION: return NSURLErrorServerCertificateUntrusted;
        case CURLE_SSL_CONNECT_ERROR: return NSURLErrorSecureConnectionFailed;
        case CURLE_ABORTED_BY_CALLBACK: return NSURLErrorCancelled;
        default: return 0;
    }
}
} // namespace

@implementation SPEPandoraRequest {
    std::atomic<bool> _cancelled;
}

- (instancetype)init {
    if ((self = [super init])) {
        _cancelled = false;
        _transport = @"";
        static const CURLcode initialized = curl_global_init(CURL_GLOBAL_DEFAULT);
        if (initialized == CURLE_OK) {
            const auto *version = curl_version_info(CURLVERSION_NOW);
            _transport = [NSString stringWithUTF8String:version->ssl_version ?: ""];
        }
    }
    return self;
}

- (void)cancel {
    _cancelled = true;
}

- (int32_t)sendJSON:(NSData *)body token:(NSString *)token {
    if (body.length == 0 || !token.length ||
        [token rangeOfCharacterFromSet:NSCharacterSet.controlCharacterSet].location != NSNotFound) return 401;
    if (_cancelled) return NSURLErrorCancelled;
    if (![_transport hasPrefix:@"OpenSSL/"]) return NSURLErrorSecureConnectionFailed;
    NSURL *url = [NSBundle.mainBundle URLForResource:@"pandora" withExtension:@"pem" subdirectory:@"GigaEdge"];
    NSData *ca = url ? [NSData dataWithContentsOfURL:url] : nil;
    if (!ca.length) return NSURLErrorServerCertificateUntrusted;
    curl_blob root{const_cast<void *>(ca.bytes), ca.length, CURL_BLOB_COPY};
    std::unique_ptr<CURL, decltype(&curl_easy_cleanup)> handle(curl_easy_init(), curl_easy_cleanup);
    auto *client = handle.get();
    if (!client) return 0;
    NSMutableData *reply = [NSMutableData data];
    if (curl_easy_setopt(client, CURLOPT_URL, chatURL) ||
        curl_easy_setopt(client, CURLOPT_PROTOCOLS_STR, "https") ||
        curl_easy_setopt(client, CURLOPT_FOLLOWLOCATION, 0L) ||
        curl_easy_setopt(client, CURLOPT_CAINFO_BLOB, &root) ||
        curl_easy_setopt(client, CURLOPT_SSL_VERIFYPEER, 1L) ||
        curl_easy_setopt(client, CURLOPT_SSL_VERIFYHOST, 2L) ||
        curl_easy_setopt(client, CURLOPT_SSLVERSION, static_cast<long>(CURL_SSLVERSION_TLSv1_2)) ||
        curl_easy_setopt(client, CURLOPT_NOSIGNAL, 1L) ||
        curl_easy_setopt(client, CURLOPT_CONNECTTIMEOUT, 8L) ||
        curl_easy_setopt(client, CURLOPT_TIMEOUT, 30L) ||
        curl_easy_setopt(client, CURLOPT_XFERINFOFUNCTION, interrupted) ||
        curl_easy_setopt(client, CURLOPT_XFERINFODATA, &_cancelled) ||
        curl_easy_setopt(client, CURLOPT_NOPROGRESS, 0L) ||
        curl_easy_setopt(client, CURLOPT_WRITEFUNCTION, appendReply) ||
        curl_easy_setopt(client, CURLOPT_WRITEDATA, (__bridge void *)reply)) return 0;

    std::unique_ptr<curl_slist, decltype(&curl_slist_free_all)> headers(nullptr, curl_slist_free_all);
    if (body) {
        headers.reset(curl_slist_append(nullptr, "Content-Type: application/json"));
        if (!headers || curl_easy_setopt(client, CURLOPT_HTTPHEADER, headers.get()) ||
            curl_easy_setopt(client, CURLOPT_HTTPAUTH, static_cast<long>(CURLAUTH_BEARER)) ||
            curl_easy_setopt(client, CURLOPT_XOAUTH2_BEARER, token.UTF8String) ||
            curl_easy_setopt(client, CURLOPT_POSTFIELDSIZE_LARGE, static_cast<curl_off_t>(body.length)) ||
            curl_easy_setopt(client, CURLOPT_COPYPOSTFIELDS, body.bytes)) return 0;
    }
    const auto result = curl_easy_perform(client);
    if (result != CURLE_OK) return failure(result);
    long status = 0;
    if (curl_easy_getinfo(client, CURLINFO_RESPONSE_CODE, &status) != CURLE_OK) return 0;
    if (body && status == 200) _answerJSON = [[NSString alloc] initWithData:reply encoding:NSUTF8StringEncoding];
    return static_cast<int32_t>(status);
}
@end
