package cloud9.bookcloud;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BookCloudApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookCloudApplication.class, args);
    }

    /** Single source of "now", so date-dependent rules can be tested deterministically. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
