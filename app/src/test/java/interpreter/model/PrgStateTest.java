package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {

    @Test
    void idsAreDistinct() {
        PrgState a = PrgState.of(new NopStmt());
        PrgState b = PrgState.of(new NopStmt());
        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void isNotCompletedWhileTheStackHasStatements() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepExecutesOnlyTheTopStatement() throws MyException {
        PrgState state = PrgState.of(Examples.EX1);
        state.oneStep();
        assertEquals(new VarDeclStmt("v", new IntType()), state.getExeStack().pop());
        assertFalse(state.getSymTable().isDefined("v"));
    }

    @Test
    void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();
        assertThrows(StatementException.class, state::oneStep);
    }

    @Test
    void logStringStartsWithTheId() {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.toLogString().startsWith("Id: " + state.getId() + "\n"));
    }
}