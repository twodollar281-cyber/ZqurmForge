#ifndef ZQURM_SURFACE_H
#define ZQURM_SURFACE_H

#include <android/native_window.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    int32_t action;
    int32_t pointer_id;
    float x;
    float y;
    int64_t event_time_ms;
} ZqurmTouchEvent;

typedef struct {
    int32_t action;
    int32_t android_key_code;
    int32_t unicode_code_point;
    int32_t meta_state;
    int64_t event_time_ms;
} ZqurmKeyEvent;

ANativeWindow *zqurm_surface_acquire(void);
int zqurm_surface_poll_touch(ZqurmTouchEvent *event_out);
int zqurm_surface_poll_key(ZqurmKeyEvent *event_out);
void zqurm_surface_set_size(int32_t width, int32_t height);

#ifdef __cplusplus
}
#endif

#endif
