package com.example.workcode;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Качество онлайн-выдачи: нормализация названий, отсев мусора и приоритет хороших треков. */
final class TrackQuality {

    /** Название только из цифр/кодов или серийный номер. */
    private static final Pattern JUNK = Pattern.compile(
            "^([\\d\\s._-]+|[a-zA-Z]{1,4}\\d{4,}.*|.*\\d{5,}.*)$");
    private static final Pattern EXTENSION = Pattern.compile(
            "(?i)\\.(mp3|ogg|flac|wav|m4a|aac)$");

    /** Технические маркеры архивных оцифровок в названии. */
    private static final Pattern TECHNICAL = Pattern.compile(
            "(?i)(^|[^a-z])(tut-|side ?a|side ?b|part ?0|c075)");

    /** Максимум 5 минут для онлайн-треков: локальные файлы не ограничиваются. */
    static final long MAX_ONLINE_DURATION_MS = 5L * 60L * 1000L;

    private TrackQuality() {
    }

    /** Обрезает расширение файла и лишние пробелы/подчёркивания. */
    static String normalizeTitle(String raw) {
        if (raw == null) return "";
        String title = EXTENSION.matcher(raw.trim()).replaceAll("");
        title = title.replace('_', ' ');
        title = title.replaceAll("\\s+", " ").trim();
        return title;
    }

    /** Техническая или архивная запись без нормального названия. */
    static boolean isJunk(String rawTitle, String artist) {
        String title = normalizeTitle(rawTitle);
        // Слишком короткое название.
        if (title.length() < 2) return true;
        // Только цифры, коды, длинные серийные номера.
        if (JUNK.matcher(title).matches()) return true;
        // Технические маркеры архивных оцифровок: tut-, SideA/B, Part0, C075.
        if (TECHNICAL.matcher(title).find()) return true;
        // Email-адреса и служебные подписи в имени исполнителя.
        String a = artist == null ? "" : artist.trim();
        if (a.contains("@")) return true;
        // Не-музыкальная запись: архивариус без настоящего исполнителя.
        return ("Internet Archive".equalsIgnoreCase(a) || a.isEmpty())
                && title.toLowerCase(Locale.ROOT).matches(".*(interview|lecture|speech|talk|podcast).*");
    }

    /** Хороший трек: обложка, исполнитель и реальная длительность. */
    static boolean isGood(Track t) {
        if (t == null) return false;
        boolean hasCover = !t.cover.isEmpty() && !t.cover.contains("waveform");
        boolean hasArtist = !t.artist.isEmpty()
                && !"Неизвестный исполнитель".equals(t.artist)
                && !"Internet Archive".equalsIgnoreCase(t.artist);
        return hasCover && hasArtist && t.durationMs > 30_000L;
    }

    /** Убирает мусор и ставит хорошие треки в начало, сохраняя остальной порядок. */
    static List<Track> clean(List<Track> in) {
        java.util.ArrayList<Track> good = new java.util.ArrayList<>();
        java.util.ArrayList<Track> rest = new java.util.ArrayList<>();
        if (in == null) return good;
        for (Track t : in) {
            if (t == null) continue;
            // Часовые миксы, стримы и подкасты в онлайн-ленте не нужны.
            if (t.durationMs > MAX_ONLINE_DURATION_MS) continue;
            if (isJunk(t.title, t.artist)) continue;
            if (isGood(t)) good.add(t);
            else rest.add(t);
        }
        good.addAll(rest);
        return good;
    }
}
