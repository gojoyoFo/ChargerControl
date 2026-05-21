#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <string>
#include <fcntl.h>
#include <unistd.h>
#include <sys/wait.h>

extern "C" JNIEXPORT jint JNICALL
Java_com_chargercontrol_utils_BatteryControl_executeRoot(JNIEnv* env, jobject obj, jstring command) {
    const char* cmd = env->GetStringUTFChars(command, 0);

    int pipefd[2];
    pipe(pipefd);

    pid_t pid = fork();
    if (pid == 0) {
        close(pipefd[0]);
        write(pipefd[1], cmd, strlen(cmd));
        write(pipefd[1], "\nexit\n", 6);
        close(pipefd[1]);
        execl("/system/bin/su", "su", nullptr);
        _exit(1);
    }

    close(pipefd[1]);
    int status = 0;
    waitpid(pid, &status, 0);
    close(pipefd[0]);

    env->ReleaseStringUTFChars(command, cmd);
    return WEXITSTATUS(status);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_chargercontrol_utils_BatteryControl_optimizeKernel(JNIEnv* env, jobject obj, jboolean powerSave) {
    const char* gov = powerSave ? "powersave" : "schedutil";
    char cmd[256];
    snprintf(cmd, sizeof(cmd),
        "echo %s > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", gov);

    int pipefd[2];
    pipe(pipefd);

    pid_t pid = fork();
    if (pid == 0) {
        close(pipefd[0]);
        write(pipefd[1], cmd, strlen(cmd));
        write(pipefd[1], "\nexit\n", 6);
        close(pipefd[1]);
        execl("/system/bin/su", "su", nullptr);
        _exit(1);
    }

    close(pipefd[1]);
    int status = 0;
    waitpid(pid, &status, 0);
    close(pipefd[0]);
    return WEXITSTATUS(status);
}
