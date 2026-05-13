#include <android/log.h>
#include <jni.h>
#include <pthread.h>
#include <cstring>
#include <cctype>

static const char *kTAG = "jniCallback";
#define LOGI(...) \
  ((void)__android_log_print(ANDROID_LOG_INFO, kTAG, __VA_ARGS__))
#define LOGW(...) \
  ((void)__android_log_print(ANDROID_LOG_WARN, kTAG, __VA_ARGS__))
#define LOGE(...) \
  ((void)__android_log_print(ANDROID_LOG_ERROR, kTAG, __VA_ARGS__))

typedef struct jni_context {
    JavaVM *javaVM;
    jclass jniSingletonClz;
    jobject jniSingletonObj;
    jmethodID jniMethodID;
} JniContext;
JniContext g_ctx;

struct log_lambda {
    explicit log_lambda(const struct __android_log_message *log_message) : log_message(
            log_message) {}

    void operator()() const {
        JNIEnv *env;
        g_ctx.javaVM->GetEnv((void **) &env, JNI_VERSION_1_6);
        const char *priorityString;
        int priority = log_message->priority;
        if (priority == ANDROID_LOG_FATAL) {
            if (log_message->file != nullptr) {
                g_ctx.javaVM->DetachCurrentThread();
            }
        }
        switch (priority) {
            case ANDROID_LOG_VERBOSE:
                priorityString = "V";
                break;
            case ANDROID_LOG_DEBUG:
                priorityString = "D";
                break;
            case ANDROID_LOG_INFO:
                priorityString = "I";
                break;
            case ANDROID_LOG_WARN:
                priorityString = "W";
                break;
            case ANDROID_LOG_ERROR:
                priorityString = "E";
                break;
            default:
                priorityString = "A";
        }
        const char *tagString = log_message->tag;
        const char *msgString = log_message->message;
        const char *logArray[] = {priorityString, tagString, msgString};
        int size = sizeof(logArray) / sizeof(logArray[0]);
        jclass stringClass = env->FindClass("java/lang/String");
        jobjectArray jArray = env->NewObjectArray(size, stringClass, nullptr);
        for (int i = 0; i < size; i++) {
            jstring jStr = env->NewStringUTF(logArray[i]);
            env->SetObjectArrayElement(jArray, i, jStr);
            env->DeleteLocalRef(jStr);
        }
        env->CallVoidMethod(g_ctx.jniSingletonObj, g_ctx.jniMethodID, jArray);
    }

    const struct __android_log_message *log_message;
};

void *SetLogger(void *context) {
    JniContext *pctx = &g_ctx;
    JavaVM *javaVM = pctx->javaVM;
    JNIEnv *env;
    jint res = javaVM->GetEnv((void **) &env, JNI_VERSION_1_6);
    if (res != JNI_OK) {
        res = javaVM->AttachCurrentThread(&env, nullptr);
        if (JNI_OK != res) {
            LOGE("Failed to AttachCurrentThread, ErrorCode = %d", res);
            return nullptr;
        }
    }

    g_ctx.jniMethodID = env->GetMethodID(pctx->jniSingletonClz, "updateLog",
                                         "([Ljava/lang/String;)V");

    __android_log_set_logger([](const struct __android_log_message *log_message) {
        log_lambda(log_message).operator()();
    });

    return context;
}

void StartLogger(JNIEnv *env, jobject instance) {
    pthread_t threadInfo_;
    pthread_attr_t threadAttr_;

    pthread_attr_init(&threadAttr_);
    pthread_attr_setdetachstate(&threadAttr_, PTHREAD_CREATE_DETACHED);

    jclass clz = env->GetObjectClass(instance);
    g_ctx.jniSingletonClz = static_cast<jclass>(env->NewGlobalRef(clz));
    g_ctx.jniSingletonObj = env->NewGlobalRef(instance);

    int result = pthread_create(&threadInfo_, &threadAttr_, SetLogger, &g_ctx);
    if (result == 0) {
        pthread_attr_destroy(&threadAttr_);
    }

    (void) result;
}

void SetMinimumPriority(JNIEnv *env, jobject instance, jchar priority_char) {
    int priority;
    switch (toupper(priority_char)) {
        case 'D':
            priority = ANDROID_LOG_DEBUG;
            break;
        case 'I':
            priority = ANDROID_LOG_INFO;
            break;
        case 'W':
            priority = ANDROID_LOG_WARN;
            break;
        case 'E':
            priority = ANDROID_LOG_ERROR;
            break;
        case 'A':
            priority = ANDROID_LOG_FATAL;
            break;
        case 'S':
            priority = ANDROID_LOG_SILENT;
            break;
        default:
            priority = ANDROID_LOG_DEFAULT;
    }
    __android_log_set_minimum_priority(priority);
}

jint GetMinimumPriority(JNIEnv *env, jobject instance) {
    return __android_log_get_minimum_priority();
}

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *) {
    JNIEnv *env;
    memset(&g_ctx, 0, sizeof(g_ctx));

    g_ctx.javaVM = vm;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }

    jclass c = env->FindClass("com/github/giacomeglio/liblogcallback/LogSingleton");
    if (c == nullptr) return JNI_ERR;

    static const JNINativeMethod methods[] = {
            {"getMinimumPriority", "()I",  reinterpret_cast<void *>(GetMinimumPriority)},
            {"setMinimumPriority", "(C)V", reinterpret_cast<void *>(SetMinimumPriority)},
            {"startLogger",        "()V",  reinterpret_cast<void *>(StartLogger)}
    };
    int rc = env->RegisterNatives(c, methods, 3);
    if (rc != JNI_OK) return rc;

    return JNI_VERSION_1_6;
}
