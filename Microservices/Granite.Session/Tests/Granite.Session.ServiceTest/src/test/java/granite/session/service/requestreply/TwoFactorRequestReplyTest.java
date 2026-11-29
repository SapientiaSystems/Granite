//////////////////////////////////////////////////////////////////////////////
// TwoFactorRequestReplyTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.service.requestreply;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class TwoFactorRequestReplyTest
{
    private static final String CODE           = "482913";
    private static final String TRANSACTION_ID = "pending-transaction-0123456789";
    private static final String DESTINATION    = "j•••@example.com";

    @Test
    void
    verifyRequestIsFluent()
    {
        VerifyLoginCodeRequest target = new VerifyLoginCodeRequest();

        assertSame(target,target.setTransactionId(TRANSACTION_ID));
        assertSame(target,target.setCode(CODE));
        assertSame(target,target.setDeviceId("device-1"));
        assertSame(target,target.setRequestId(UUID.randomUUID()));
        assertEquals(TRANSACTION_ID,target.getTransactionId());
        assertEquals(CODE,target.getCode());
        assertEquals("device-1",target.getDeviceId());
    }

    @Test
    void
    verifyRequestToStringHidesSecrets()
    {
        String text =
            new VerifyLoginCodeRequest()
                .setTransactionId(TRANSACTION_ID)
                .setCode(CODE)
                .setDeviceId("device-1")
                .toString();

        assertFalse(text.contains(CODE));
        assertFalse(text.contains(TRANSACTION_ID));
    }

    @Test
    void
    loginReplyCarriesTheCodeStep()
    {
        LoginReply target =
            new LoginReply()
                .setSuccess(true)
                .setCodeRequired(true)
                .setTransactionId(TRANSACTION_ID)
                .setCodeDestination(DESTINATION);

        assertTrue(target.isCodeRequired());
        assertEquals(TRANSACTION_ID,target.getTransactionId());
        assertEquals(DESTINATION,target.getCodeDestination());
        assertFalse(new LoginReply().isCodeRequired());
    }

    @Test
    void
    loginReplyToStringHidesTheTransactionId()
    {
        String text =
            new LoginReply()
                .setSuccess(true)
                .setCodeRequired(true)
                .setTransactionId(TRANSACTION_ID)
                .setCodeDestination(DESTINATION)
                .toString();

        assertFalse(text.contains(TRANSACTION_ID));
        assertTrue(text.contains("codeRequired=true"));
    }

    @Test
    void
    loginReplyRoundTripsThroughJson()
        throws Exception
    {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        LoginReply   copy   =
            mapper.readValue(
                mapper.writeValueAsString(
                    new LoginReply()
                        .setSuccess(true)
                        .setCodeRequired(true)
                        .setTransactionId(TRANSACTION_ID)
                        .setCodeDestination(DESTINATION)),
                LoginReply.class);

        assertTrue(copy.isCodeRequired());
        assertEquals(TRANSACTION_ID,copy.getTransactionId());
        assertEquals(DESTINATION,copy.getCodeDestination());
    }

    @Test
    void
    verifyRequestRoundTripsThroughJson()
        throws Exception
    {
        ObjectMapper           mapper = new ObjectMapper().findAndRegisterModules();
        VerifyLoginCodeRequest copy   =
            mapper.readValue(
                mapper.writeValueAsString(
                    new VerifyLoginCodeRequest()
                        .setTransactionId(TRANSACTION_ID)
                        .setCode(CODE)
                        .setDeviceId("device-1")),
                VerifyLoginCodeRequest.class);

        assertEquals(TRANSACTION_ID,copy.getTransactionId());
        assertEquals(CODE,copy.getCode());
        assertEquals("device-1",copy.getDeviceId());
    }
}

//////////////////////////////////////////////////////////////////////////////
