#include <jni.h>
#include <android/bitmap.h>
#include <android/imagedecoder.h>
#include <android/api-level.h>

#include <algorithm>
#include <cstdint>
#include <limits>
#include <dlfcn.h>

extern "C"
JNIEXPORT jobject JNICALL
Java_com_dhanesh_prostudiopro_NativeDngDecoder_nativeDecode(
        JNIEnv* env, jobject /* thiz */, jint fileDescriptor, jint maxDimension) {
    if (android_get_device_api_level() < 30 || fileDescriptor < 0 || maxDimension <= 0) {
        return nullptr;
    }

    // AImageDecoder was introduced in API 30. Resolve its symbols at runtime so
    // this library can still be packaged in an app whose minimum SDK is 26.
    void* decoderLibrary = dlopen("libjnigraphics.so", RTLD_NOW | RTLD_LOCAL);
    if (decoderLibrary == nullptr) return nullptr;

    using CreateFromFdFn = int (*)(int, AImageDecoder**);
    using GetHeaderInfoFn = const AImageDecoderHeaderInfo* (*)(const AImageDecoder*);
    using GetDimensionFn = int32_t (*)(const AImageDecoderHeaderInfo*);
    using SetTargetSizeFn = int (*)(AImageDecoder*, int32_t, int32_t);
    using SetBitmapFormatFn = int (*)(AImageDecoder*, int32_t);
    using GetMinimumStrideFn = size_t (*)(AImageDecoder*);
    using DecodeImageFn = int (*)(AImageDecoder*, void*, size_t, size_t);
    using DeleteDecoderFn = void (*)(AImageDecoder*);

    const auto createFromFd = reinterpret_cast<CreateFromFdFn>(
        dlsym(decoderLibrary, "AImageDecoder_createFromFd"));
    const auto getHeaderInfo = reinterpret_cast<GetHeaderInfoFn>(
        dlsym(decoderLibrary, "AImageDecoder_getHeaderInfo"));
    const auto getWidth = reinterpret_cast<GetDimensionFn>(
        dlsym(decoderLibrary, "AImageDecoderHeaderInfo_getWidth"));
    const auto getHeight = reinterpret_cast<GetDimensionFn>(
        dlsym(decoderLibrary, "AImageDecoderHeaderInfo_getHeight"));
    const auto setTargetSize = reinterpret_cast<SetTargetSizeFn>(
        dlsym(decoderLibrary, "AImageDecoder_setTargetSize"));
    const auto setBitmapFormat = reinterpret_cast<SetBitmapFormatFn>(
        dlsym(decoderLibrary, "AImageDecoder_setAndroidBitmapFormat"));
    const auto getMinimumStride = reinterpret_cast<GetMinimumStrideFn>(
        dlsym(decoderLibrary, "AImageDecoder_getMinimumStride"));
    const auto decodeImage = reinterpret_cast<DecodeImageFn>(
        dlsym(decoderLibrary, "AImageDecoder_decodeImage"));
    const auto deleteDecoder = reinterpret_cast<DeleteDecoderFn>(
        dlsym(decoderLibrary, "AImageDecoder_delete"));

    if (createFromFd == nullptr || getHeaderInfo == nullptr || getWidth == nullptr ||
        getHeight == nullptr || setTargetSize == nullptr || setBitmapFormat == nullptr ||
        getMinimumStride == nullptr || decodeImage == nullptr || deleteDecoder == nullptr) {
        dlclose(decoderLibrary);
        return nullptr;
    }

    AImageDecoder* decoder = nullptr;
    jobject bitmap = nullptr;
    void* pixels = nullptr;
    bool pixelsLocked = false;

    const int createResult = createFromFd(fileDescriptor, &decoder);
    if (createResult != ANDROID_IMAGE_DECODER_SUCCESS || decoder == nullptr) {
        dlclose(decoderLibrary);
        return nullptr;
    }

    const auto releaseResources = [&]() {
        if (pixelsLocked && bitmap != nullptr) {
            AndroidBitmap_unlockPixels(env, bitmap);
            pixelsLocked = false;
        }
        if (decoder != nullptr) {
            deleteDecoder(decoder);
            decoder = nullptr;
        }
        if (decoderLibrary != nullptr) {
            dlclose(decoderLibrary);
            decoderLibrary = nullptr;
        }
    };

    const AImageDecoderHeaderInfo* header = getHeaderInfo(decoder);
    if (header == nullptr) {
        releaseResources();
        return nullptr;
    }

    const int32_t sourceWidth = getWidth(header);
    const int32_t sourceHeight = getHeight(header);
    if (sourceWidth <= 0 || sourceHeight <= 0) {
        releaseResources();
        return nullptr;
    }

    const int32_t largestSide = std::max(sourceWidth, sourceHeight);
    if (largestSide > maxDimension) {
        const double scale = static_cast<double>(maxDimension) /
                             static_cast<double>(largestSide);
        const int32_t targetWidth = std::max(1, static_cast<int32_t>(sourceWidth * scale));
        const int32_t targetHeight = std::max(1, static_cast<int32_t>(sourceHeight * scale));
        if (setTargetSize(decoder, targetWidth, targetHeight) !=
            ANDROID_IMAGE_DECODER_SUCCESS) {
            releaseResources();
            return nullptr;
        }
    }

    if (setBitmapFormat(decoder, ANDROID_BITMAP_FORMAT_RGBA_8888) !=
        ANDROID_IMAGE_DECODER_SUCCESS) {
        releaseResources();
        return nullptr;
    }

    const AImageDecoderHeaderInfo* outputHeader = getHeaderInfo(decoder);
    if (outputHeader == nullptr) {
        releaseResources();
        return nullptr;
    }
    const int32_t width = getWidth(outputHeader);
    const int32_t height = getHeight(outputHeader);
    if (width <= 0 || height <= 0) {
        releaseResources();
        return nullptr;
    }

    jclass bitmapClass = env->FindClass("android/graphics/Bitmap");
    jclass configClass = env->FindClass("android/graphics/Bitmap$Config");
    if (bitmapClass == nullptr || configClass == nullptr) {
        releaseResources();
        return nullptr;
    }

    jfieldID configField = env->GetStaticFieldID(
        configClass, "ARGB_8888", "Landroid/graphics/Bitmap$Config;");
    jmethodID createBitmap = env->GetStaticMethodID(
        bitmapClass, "createBitmap",
        "(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    if (configField == nullptr || createBitmap == nullptr) {
        releaseResources();
        return nullptr;
    }

    jobject config = env->GetStaticObjectField(configClass, configField);
    bitmap = env->CallStaticObjectMethod(bitmapClass, createBitmap, width, height, config);
    if (bitmap == nullptr || env->ExceptionCheck()) {
        releaseResources();
        return nullptr;
    }

    AndroidBitmapInfo bitmapInfo{};
    if (AndroidBitmap_getInfo(env, bitmap, &bitmapInfo) != ANDROID_BITMAP_RESULT_SUCCESS ||
        bitmapInfo.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        bitmapInfo.width != static_cast<uint32_t>(width) ||
        bitmapInfo.height != static_cast<uint32_t>(height)) {
        releaseResources();
        return nullptr;
    }

    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS ||
        pixels == nullptr) {
        releaseResources();
        return nullptr;
    }
    pixelsLocked = true;

    const size_t minimumStride = getMinimumStride(decoder);
    if (bitmapInfo.stride < minimumStride ||
        bitmapInfo.stride == 0 ||
        bitmapInfo.height > std::numeric_limits<size_t>::max() / bitmapInfo.stride) {
        releaseResources();
        return nullptr;
    }

    const size_t bufferSize = static_cast<size_t>(bitmapInfo.stride) * bitmapInfo.height;
    const int decodeResult = decodeImage(decoder, pixels, bitmapInfo.stride, bufferSize);
    releaseResources();

    if (decodeResult != ANDROID_IMAGE_DECODER_SUCCESS) return nullptr;
    return bitmap;
}
