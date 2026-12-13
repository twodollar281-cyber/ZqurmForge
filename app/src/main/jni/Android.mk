LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := zqurm_jvm
LOCAL_SRC_FILES := zqurm_jvm.c
LOCAL_LDLIBS := -llog -ldl
LOCAL_CFLAGS := -Wall -Wextra -Werror=return-type
include $(BUILD_SHARED_LIBRARY)
