LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := zqurm_jvm
LOCAL_SRC_FILES := zqurm_jvm.c
LOCAL_LDLIBS := -llog -ldl
LOCAL_CFLAGS := -Wall -Wextra -Werror=return-type
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := zqurm_surface
LOCAL_SRC_FILES := zqurm_surface.c
LOCAL_LDLIBS := -landroid -llog
LOCAL_CFLAGS := -Wall -Wextra -Werror=return-type
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := zqurm_egl
LOCAL_SRC_FILES := zqurm_egl.c
LOCAL_LDLIBS := -landroid -llog -lEGL -lGLESv3
LOCAL_CFLAGS := -Wall -Wextra -Werror=return-type
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := zqurm_glfw_input
LOCAL_SRC_FILES := zqurm_glfw_input.c
LOCAL_LDLIBS := -llog
LOCAL_CFLAGS := -Wall -Wextra -Werror=return-type
include $(BUILD_SHARED_LIBRARY)
