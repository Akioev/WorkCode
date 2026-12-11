package com.example.workcode;

/** Владелец шторки «Сервисы»: узнаёт о подключении или отключении VK. */
interface ServicesListener {
    /** Аккаунт VK подключён или отключён: экраны перечитывают состояние. */
    void onVkSessionChanged();
}
