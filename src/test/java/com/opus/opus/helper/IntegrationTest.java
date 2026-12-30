package com.opus.opus.helper;

import com.opus.opus.global.security.JwtProvider;
import com.opus.opus.global.util.AuthRedisUtil;
import com.opus.opus.global.util.CacheRedisUtil;
import com.opus.opus.modules.file.application.FileDocumentCommandService;
import com.opus.opus.modules.file.application.FileFeedbackCommandService;
import com.opus.opus.modules.file.application.FileImageCommandService;
import com.opus.opus.modules.file.application.FileQueryService;
import com.opus.opus.modules.file.application.storage.FileStorage;
import com.opus.opus.global.util.GoogleTokenManager;
import com.opus.opus.global.util.MailUtil;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.CharacterEncodingFilter;

@Transactional
@SpringBootTest(properties = "scheduler.submission-deadline.enabled=false")
@AutoConfigureMockMvc
public abstract class IntegrationTest extends ApiTestHelper {

    @Autowired
    protected AuthRedisUtil authRedisUtil;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JwtProvider jwtProvider;

    @MockitoBean
    protected MailUtil mailUtil;

    @TestBean(name = "mailTaskExecutor")
    private Executor mailTaskExecutor;

    @MockitoBean
    protected GoogleTokenManager googleTokenManager;

    @MockitoBean
    protected FileImageCommandService fileImageCommandService;

    @MockitoBean
    protected FileFeedbackCommandService fileFeedbackCommandService;

    @MockitoBean
    protected FileDocumentCommandService fileDocumentCommandService;

    @MockitoBean
    protected FileQueryService fileQueryService;

    @MockitoBean
    protected FileStorage fileStorage;

    @MockitoBean
    protected CacheRedisUtil cacheRedisUtil;

    @BeforeEach
    void setUp(final WebApplicationContext context) {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new CharacterEncodingFilter("UTF-8", true))
                .build();
    }

    static Executor mailTaskExecutor() {
        return new SyncTaskExecutor();
    }
}
