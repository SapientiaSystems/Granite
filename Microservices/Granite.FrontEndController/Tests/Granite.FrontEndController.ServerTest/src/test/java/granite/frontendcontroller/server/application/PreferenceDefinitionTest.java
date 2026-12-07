//////////////////////////////////////////////////////////////////////////////
// PreferenceDefinitionTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.frontendcontroller.server.application;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class PreferenceDefinitionTest
{
    @Test
    public void
    aRangedNumberAcceptsOnlyValuesInItsRange()
    {
        PreferenceDefinition history = PreferenceDefinition.number("granite.systemLogHistory",5000,100,10000);

        assertTrue(history.isValid(100));
        assertTrue(history.isValid(10000));
        assertTrue(history.isValid(2500.0));
        assertFalse(history.isValid(99));
        assertFalse(history.isValid(10001));
        assertFalse(history.isValid(Double.NaN));
        assertFalse(history.isValid("5000"));
        assertEquals(100.0,history.getMinimum());
        assertEquals(10000.0,history.getMaximum());
    }

    @Test
    public void
    anUnrangedNumberAcceptsAnyNumber()
    {
        assertTrue(PreferenceDefinition.number("size",3).isValid(-1000000));
    }

    @Test
    public void
    anInvalidRangeOrDefaultIsRefused()
    {
        assertThrows(IllegalArgumentException.class,() -> PreferenceDefinition.number("n",5,10,1));
        assertThrows(IllegalArgumentException.class,() -> PreferenceDefinition.number("n",50,1,10));
    }
}

//////////////////////////////////////////////////////////////////////////////
