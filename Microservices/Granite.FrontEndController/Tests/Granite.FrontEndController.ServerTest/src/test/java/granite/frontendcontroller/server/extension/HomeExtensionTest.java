//////////////////////////////////////////////////////////////////////////////
// HomeExtensionTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.extension;

import granite.frontendcontroller.server.configuration.GraniteMockClientsConfiguration;
import granite.frontendcontroller.server.configuration.MvcTestSupport;
import granite.frontendcontroller.server.control.home.InitializeHomeView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("CommitStage")
public
class HomeExtensionTest
{
    private static final String PATH = "/frontendcontroller-user-service";

    private AnnotationConfigWebApplicationContext context;

    @AfterEach
    public void
    tearDown()
    {
        if (context != null)
            context.close();
    }

    @Test
    public void
    applicationReplacesHomeWithItsOwnOutput()
        throws Exception
    {
        getHomeOutput(start(PoplarFrontEndControllerConfiguration.class))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.output.greeting").value(PoplarFrontEndControllerConfiguration.GREETING))
            .andExpect(jsonPath("$.output.destination").value("HomeView"));
    }

    @Test
    public void
    graniteHomeIsTheDefault()
        throws Exception
    {
        getHomeOutput(start(GraniteMockClientsConfiguration.class))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.output.failureMessages[0]").value(InitializeHomeView.NOT_AUTHENTICATED))
            .andExpect(jsonPath("$.output.greeting").doesNotExist());
    }

    private MockMvc
    start(Class<?> configuration)
    {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context
            .getEnvironment()
            .getPropertySources()
            .addFirst(new MapPropertySource("test",Map.of("granite.frontendcontroller.service-path",PATH,"granite.security.jwt.jwk-set-uri","https://session.invalid/.well-known/jwks.json")));
        context.register(MvcTestSupport.class,configuration);
        context.refresh();

        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions
    getHomeOutput(MockMvc mvc)
        throws Exception
    {
        MvcResult started =
            mvc
                .perform(
                    post(PATH + "/get-home-output")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"source\":\"Home.Current\",\"destination\":\"HomeView\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();

        return mvc.perform(asyncDispatch(started));
    }
}

//////////////////////////////////////////////////////////////////////////////
