package com.example.workcode;

/** Результат разрешения аудиопотока; вызывается в главном потоке. */
interface YtStreamCallback {
    void onStream(YtResolvedStream stream);

    void onError(String message);
}
