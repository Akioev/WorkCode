package com.example.workcode;

/** Элемент «Коллекции»: заголовок, карточка («Избранное», плейлист, альбом, исполнитель). */
final class CollectionItem {

    static final int TYPE_HEADER = 0;
    static final int TYPE_FAVORITES = 1;
    static final int TYPE_CARD = 2;

    /** Что откроется по клику на карточку. */
    static final int KIND_PLAYLIST = 0;
    static final int KIND_ALBUM = 1;
    static final int KIND_ARTIST = 2;

    final int type;
    final String title;
    final String subtitle;
    final Track art;
    final int count;
    final int kind;

    private CollectionItem(int type, String title, String subtitle, Track art, int count,
                           int kind) {
        this.type = type;
        this.title = title;
        this.subtitle = subtitle;
        this.art = art;
        this.count = count;
        this.kind = kind;
    }

    static CollectionItem header(String text) {
        return new CollectionItem(TYPE_HEADER, text, "", null, 0, KIND_PLAYLIST);
    }

    static CollectionItem favorites(int count) {
        return new CollectionItem(TYPE_FAVORITES, "Избранное", "", null, count,
                KIND_PLAYLIST);
    }

    static CollectionItem card(int kind, String title, String subtitle, Track art, int count) {
        return new CollectionItem(TYPE_CARD, title, subtitle, art, count, kind);
    }
}
