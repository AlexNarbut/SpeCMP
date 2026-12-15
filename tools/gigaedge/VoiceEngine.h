#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN
@interface SPEVoiceModels : NSObject
- (nullable NSData *)synthesize:(NSString *)text female:(BOOL)female;
- (nullable NSString *)recognize:(NSData *)pcm;
- (int32_t)pushFrame:(NSData *)pcm reset:(BOOL)reset;
- (nullable NSString *)decodePhrase;
- (BOOL)prepareTts;
- (BOOL)prepareAsr;
- (void)invalidate;
- (int32_t)memoryMiB;
- (int32_t)cpuPercent;
- (BOOL)ttsLoaded;
- (BOOL)asrLoaded;
@end

@interface SPEPandoraRequest : NSObject
@property(nonatomic, readonly, nullable) NSString *answerJSON;
@property(nonatomic, readonly) NSString *transport;
- (int32_t)sendJSON:(NSData *)body token:(NSString *)token NS_SWIFT_NAME(send(body:token:));
- (void)cancel;
@end
NS_ASSUME_NONNULL_END
