package com.umc.movie;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:StudyApplicationTests;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class StudyApplicationTests extends JwtTestSupport {

	@Test
	void contextLoads() {
	}

}
