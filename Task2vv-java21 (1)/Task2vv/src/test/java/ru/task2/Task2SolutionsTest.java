package ru.task2;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Task2SolutionsTest {
    @Test void convertsDpAndClassifiesHttp() {
        assertEquals(48, Task2Solutions.dpToPx(24, 2));
        assertEquals("Ошибка клиента", Task2Solutions.httpCategory(404));
    }

    @Test void normalizesAndMasksData() {
        assertEquals("+79990001122", Task2Solutions.normalizeRussianPhone("8 (999) 000-11-22"));
        assertEquals("a***********v@mail.ru", Task2Solutions.maskEmail("alexander.ivanov@mail.ru"));
    }

    @Test void comparesVersionsAndFormatsBytes() {
        assertEquals(1, Task2Solutions.compareVersions("1.12.0", "1.9.4"));
        assertEquals("1.5 KB", Task2Solutions.formatBytes(1536));
    }

    @Test void paginationAndSteps() {
        assertEquals(List.of(20, 21, 22, 23, 24), Task2Solutions.paginate(
                java.util.stream.IntStream.range(0, 25).boxed().toList(), 4, 5));
        assertEquals(2, Task2Solutions.countSteps(new double[]{0, 2, 0, 3, 0}, 1));
    }

    @Test void audioPlayerRejectsInvalidTransitions() {
        Task2Solutions.AudioPlayer player = new Task2Solutions.AudioPlayer();
        assertThrows(IllegalStateException.class, player::play);
        player.initialize();
        player.prepare();
        player.play();
        player.pause();
        assertEquals(Task2Solutions.PlayerState.PAUSED, player.state());
    }
}
