#include <jni.h>
#include <android/log.h>
#include <dlfcn.h>
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/utsname.h>

#define LOG_TAG "ZqurmForge-JLI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

typedef jint (*JLI_Launch_fn)(
    int argc, char **argv,
    int jargc, const char **jargv,
    int appclassc, const char **appclassv,
    const char *fullversion, const char *dotversion,
    const char *pname, const char *lname,
    jboolean javaargs, jboolean cpwildcard,
    jboolean javaw, jint ergo
);

static char *from_jstring(JNIEnv *env, jstring value) {
    if (value == NULL) return NULL;
    const char *utf = (*env)->GetStringUTFChars(env, value, NULL);
    if (utf == NULL) return NULL;
    char *copy = strdup(utf);
    (*env)->ReleaseStringUTFChars(env, value, utf);
    return copy;
}

JNIEXPORT jint JNICALL
Java_com_zqurmforge_core_NativeJvmBridge_launch(
    JNIEnv *env, jclass clazz, jstring java_home_value,
    jstring game_dir_value, jstring native_dir_value, jobjectArray args_array) {
    (void) clazz;
    if (java_home_value == NULL || args_array == NULL) {
        LOGE("javaHome or arguments are null");
        return -100;
    }

    char *java_home = from_jstring(env, java_home_value);
    char *game_dir = from_jstring(env, game_dir_value);
    char *native_dir = from_jstring(env, native_dir_value);
    if (java_home == NULL || game_dir == NULL) {
        free(java_home); free(game_dir); free(native_dir);
        return -101;
    }

    const jsize count = (*env)->GetArrayLength(env, args_array);
    char **argv = (char **) calloc((size_t) count + 2, sizeof(char *));
    if (argv == NULL) {
        free(java_home); free(game_dir); free(native_dir);
        return -102;
    }

    char java_bin[4096];
    snprintf(java_bin, sizeof(java_bin), "%s/bin/java", java_home);
    argv[0] = strdup(java_bin);
    for (jsize i = 0; i < count; i++) {
        jstring item = (jstring) (*env)->GetObjectArrayElement(env, args_array, i);
        argv[i + 1] = from_jstring(env, item);
        if (item != NULL) (*env)->DeleteLocalRef(env, item);
        if (argv[i + 1] == NULL) {
            LOGE("Could not convert JVM argument %d", (int) i);
            for (jsize k = 0; k <= i; k++) free(argv[k]);
            free(argv); free(java_home); free(game_dir); free(native_dir);
            return -103;
        }
    }
    const int argc = (int) count + 1;

    struct utsname machine_info;
    char runtime_arch[64] = "";
    if (uname(&machine_info) == 0) {
        if (strcmp(machine_info.machine, "aarch64") == 0 || strcmp(machine_info.machine, "arm64") == 0) {
            snprintf(runtime_arch, sizeof(runtime_arch), "aarch64");
        } else if (strncmp(machine_info.machine, "arm", 3) == 0) {
            snprintf(runtime_arch, sizeof(runtime_arch), "arm");
        } else if (strcmp(machine_info.machine, "x86_64") == 0) {
            snprintf(runtime_arch, sizeof(runtime_arch), "x86_64");
        } else if (strcmp(machine_info.machine, "i686") == 0 || strcmp(machine_info.machine, "i386") == 0) {
            snprintf(runtime_arch, sizeof(runtime_arch), "i386");
        }
    }

    char lib_path[8192];
    char path_value[8192];
    const char *old_path = getenv("LD_LIBRARY_PATH");
    snprintf(path_value, sizeof(path_value), "%s/bin:%s",
             java_home, getenv("PATH") != NULL ? getenv("PATH") : "");
    snprintf(lib_path, sizeof(lib_path), "%s/lib/%s/jli:%s/lib/%s:%s/lib/server:%s/lib:%s/lib/jli:%s%s%s",
             java_home, runtime_arch, java_home, runtime_arch, java_home, java_home, java_home,
             native_dir != NULL ? native_dir : "",
             old_path != NULL && old_path[0] ? ":" : "",
             old_path != NULL ? old_path : "");
    setenv("JAVA_HOME", java_home, 1);
    setenv("JRE_HOME", java_home, 1);
    setenv("HOME", game_dir, 1);
    setenv("TMPDIR", game_dir, 1);
    setenv("PATH", path_value, 1);
    setenv("LD_LIBRARY_PATH", lib_path, 1);
    if (native_dir != NULL) setenv("JAVA_LIBRARY_PATH", native_dir, 1);

    char libjli_path[4096];
    void *handle = NULL;
    const char *jli_candidates[] = {
        "%s/lib/%s/jli/libjli.so",
        "%s/lib/%s/libjli.so",
        "%s/lib/jli/libjli.so",
        "%s/lib/libjli.so"
    };
    for (size_t i = 0; i < sizeof(jli_candidates) / sizeof(jli_candidates[0]) && handle == NULL; i++) {
        snprintf(libjli_path, sizeof(libjli_path), jli_candidates[i], java_home, runtime_arch);
        handle = dlopen(libjli_path, RTLD_LAZY | RTLD_GLOBAL);
    }
    if (handle == NULL) {
        LOGE("Unable to load libjli: %s", dlerror());
        for (int i = 0; i < argc; i++) free(argv[i]);
        free(argv); free(java_home); free(game_dir); free(native_dir);
        return -104;
    }

    JLI_Launch_fn launch = (JLI_Launch_fn) dlsym(handle, "JLI_Launch");
    if (launch == NULL) {
        LOGE("libjli does not export JLI_Launch: %s", dlerror());
        dlclose(handle);
        for (int i = 0; i < argc; i++) free(argv[i]);
        free(argv); free(java_home); free(game_dir); free(native_dir);
        return -105;
    }

    char full_version[128] = "17.0.0";
    char dot_version[32] = "17";
    char release_path[4096];
    snprintf(release_path, sizeof(release_path), "%s/release", java_home);
    FILE *release_file = fopen(release_path, "r");
    if (release_file != NULL) {
        char line[512];
        while (fgets(line, sizeof(line), release_file) != NULL) {
            if (strncmp(line, "JAVA_VERSION=", 13) == 0) {
                char *start = strchr(line, '"');
                if (start != NULL) {
                    start++;
                    char *end = strchr(start, '"');
                    if (end != NULL) {
                        size_t length = (size_t) (end - start);
                        if (length > 0 && length < sizeof(full_version)) {
                            memcpy(full_version, start, length);
                            full_version[length] = '\0';
                            size_t dot_length = strcspn(full_version, ".");
                            if (dot_length >= sizeof(dot_version)) dot_length = sizeof(dot_version) - 1;
                            memcpy(dot_version, full_version, dot_length);
                            dot_version[dot_length] = '\0';
                            if (strncmp(full_version, "1.8", 3) == 0) {
                                snprintf(dot_version, sizeof(dot_version), "1.8");
                            }
                        }
                    }
                }
                break;
            }
        }
        fclose(release_file);
    }

    LOGE("Starting embedded JVM %s through JLI (argc=%d)", full_version, argc);
    jint result = launch(argc, argv, 0, NULL, 0, NULL,
                         full_version, dot_version, argv[0], "ZqurmForge",
                         JNI_FALSE, JNI_TRUE, JNI_FALSE, 0);
    LOGE("Embedded JVM returned with code %d", result);

    dlclose(handle);
    for (int i = 0; i < argc; i++) free(argv[i]);
    free(argv); free(java_home); free(game_dir); free(native_dir);
    return result;
}
