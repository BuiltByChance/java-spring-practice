package study;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ApiTest {
    @Autowired WebApplicationContext context;

    @Test void borrowThroughMvc() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        String path = "/api/books/1/borrow";
        mvc.perform(get("/api/books/9")).andExpect(status().isNotFound());
        mvc.perform(post(path).contentType("application/json").content("{\"count\":0}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post(path).contentType("application/json").content("{\"count\":2}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.left").value(0));
        mvc.perform(post(path).contentType("application/json").content("{\"count\":1}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/books/1")).andExpect(jsonPath("$.left").value(0));
    }
}
