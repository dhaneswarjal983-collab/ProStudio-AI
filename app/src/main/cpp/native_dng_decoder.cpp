#include <jni.h>
#include <android/bitmap.h>
#include <android/imagedecoder.h>
#include <android/api-level.h>

#include <algorithm>
#include <cstdint>
#include <limits>

extern "C"
JNIEXPORT jobject JNICALL
Java_com_dhanesh_prostudiopro_NativeDngDecoder_nativeDecode(
        JNIEnv* env, jobject /* thiz */, jint fileDescriptor, jint maxDimension) {
    if (android_get_device_api_level() < 30 || fileDescriptor < 0) return nullptr;

    AImageDecoder* decoder = nullptr;
    jobject bitmap = nullptr;
    void* pixels = nullptr;
    bool pixelsLocked = false;

    const int createResult = AImageDecoder_createFromFd(fileDescriptor, &decoder);
    if (createResult != ANDROID_IMAGE_DECODER_SUCCESS || decoder == nullptr) {
        return nullptr;
    }

    const AImageDecoderHeaderInfo* header = AImageDecoder_getHeaderInfo(decoder);
    const int32_t sourceWidth = AImageDecoderHeaderInfo_getWidth(header);
    const int32_t sourceHeight = AImageDecoderHeaderInfo_getHeight(header);

    if (sourceWidth <= 0 || sourceHeight <= 0 || maxDimension <= 0) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    const int32_t largestSide = std::max(sourceWidth, sourceHeight);
    if (largestSide > maxDimension) {
        const double scale = static_cast<double>(maxDimension) /
                             static_cast<double>(largestSide);
        const int32_t targetWidth = std::max(1, static_cast<int32_t>(sourceWidth * scale));
        const int32_t targetHeight = std::max(1, static_cast<int32_t>(sourceHeight * scale));
        if (AImageDecoder_setTargetSize(decoder, targetWidth, targetHeight) !=
            ANDROID_IMAGE_DECODER_SUCCESS) {
            AImageDecoder_delete(decoder);
            return nullptr;
        }
    }

    if (AImageDecoder_setAndroidBitmapFormat(decoder, ANDROID_BITMAP_FORMAT_RGBA_8888) !=
        ANDROID_IMAGE_DECODER_SUCCESS) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    const AImageDecoderHeaderInfo* outputHeader = AImageDecoder_getHeaderInfo(decoder);
    const int32_t width = AImageDecoderHeaderInfo_getWidth(outputHeader);
    const int32_t height = AImageDecoderHeaderInfo_getHeight(outputHeader);
    if (width <= 0 || height <= 0) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    jclass bitmapClass = env->FindClass("android/graphics/Bitmap");
    jclass configClass = env->FindClass("android/graphics/Bitmap$Config");
    if (bitmapClass == nullptr || configClass == nullptr) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }
    jfieldID configField = env->GetStaticFieldID(
        configClass, "ARGB_8888", "Landroid/graphics/Bitmap$Config;");
    jmethodID createBitmap = env->GetStaticMethodID(
        bitmapClass, "createBitmap",
        "(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    if (configField == nullptr || createBitmap == nullptr) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }
    jobject config = env->GetStaticObjectField(configClass, configField);
    bitmap = env->CallStaticObjectMethod(bitmapClass, createBitmap, width, height, config);
    if (bitmap == nullptr || env->ExceptionCheck()) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    AndroidBitmapInfo bitmapInfo{};
    if (AndroidBitmap_getInfo(env, bitmap, &bitmapInfo) != ANDROID_BITMAP_RESULT_SUCCESS ||
        bitmapInfo.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        bitmapInfo.width != static_cast<uint32_t>(width) ||
        bitmapInfo.height != static_cast<uint32_t>(height)) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS ||
        pixels == nullptr) {
        AImageDecoder_delete(decoder);
        return nullptr;
    }
    pixelsLocked = true;

    const size_t minimumStride = AImageDecoder_getMinimumStride(decoder);
    if (bitmapInfo.stride < minimumStride ||
        bitmapInfo.height > std::numeric_limits<size_t>::max() / bitmapInfo.stride) {
        AndroidBitmap_unlockPixels(env, bitmap);
        AImageDecoder_delete(decoder);
        return nullptr;
    }

    const size_t bufferSize = static_cast<size_t>(bitmapInfo.stride) * bitmapInfo.height;
    const int decodeResult = AImageDecoder_decodeImage(
        decoder, pixels, bitmapInfo.stride, bufferSize);

    if (pixelsLocked) AndroidBitmap_unlockPixels(env, bitmap);
    AImageDecoder_delete(decoder);

    if (decodeResult != ANDROID_IMAGE_DECODER_SUCCESS) return nullptr;
    return bitmap;
}
