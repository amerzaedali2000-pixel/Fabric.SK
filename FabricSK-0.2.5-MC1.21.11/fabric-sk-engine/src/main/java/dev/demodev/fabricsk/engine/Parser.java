
package dev.demodev.fabricsk.engine;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static dev.demodev.fabricsk.engine.Lexer.Type.*;
import dev.demodev.fabricsk.engine.ScriptModel.*;

public final class Parser {
    public Script parse(Path path, String source)
            throws ScriptSyntaxException {

        List<Lexer.Token> t = new Lexer().lex(source);
        int i = 0;
        List<ScriptCommand> commands = new ArrayList<>();

        while (t.get(i).type() != EOF) {
            if (t.get(i).type() == NEWLINE) {
                i++;
                continue;
            }

            Lexer.Token start = t.get(i++);

            if (start.type() != WORD ||
                    !start.value().equalsIgnoreCase("command"))
                throw err(start, "Expected command declaration.");

            if (t.get(i).type() != WORD ||
                    !t.get(i).value().startsWith("/"))
                throw err(t.get(i), "Expected command name.");

            String name = t.get(i++).value().substring(1);

            if (t.get(i).type() != COLON)
                throw err(t.get(i), "Expected ':'.");

            i++;
            i = skipLine(t, i);

            if (t.get(i).type() != INDENT)
                throw err(t.get(i), "Expected indentation.");

            i++;

            if (t.get(i).type() != WORD ||
                    !t.get(i).value().equalsIgnoreCase("trigger"))
                throw err(t.get(i), "Expected trigger.");

            i++;

            if (t.get(i).type() != COLON)
                throw err(t.get(i), "Expected ':'.");

            i++;
            i = skipLine(t, i);

            if (t.get(i).type() != INDENT)
                throw err(t.get(i), "Expected trigger indentation.");

            i++;

            List<Statement> statements = new ArrayList<>();

            while (t.get(i).type() != DEDENT &&
                    t.get(i).type() != EOF) {

                if (t.get(i).type() == NEWLINE) {
                    i++;
                    continue;
                }

                Lexer.Token stmt = t.get(i++);

                if (stmt.type() != WORD)
                    throw err(stmt, "Expected statement.");

                String type = stmt.value().toLowerCase();

                if (type.equals("send")) {
                    if (t.get(i).type() != STRING)
                        throw err(t.get(i), "Expected quoted text.");

                    String message = t.get(i++).value();
                    boolean toPlayer = false;

                    if (t.get(i).type() == WORD &&
                            t.get(i).value().equalsIgnoreCase("to")) {
                        i++;

                        if (t.get(i).type() != WORD ||
                                !t.get(i).value().equalsIgnoreCase("player"))
                            throw err(t.get(i), "Expected player.");

                        i++;
                        toPlayer = true;
                    }

                    statements.add(
                        new SendStatement(message, toPlayer, stmt.line())
                    );

                } else if (type.equals("give")) {
                    if (t.get(i).type() != WORD)
                        throw err(t.get(i), "Expected item name.");

                    String item = t.get(i++).value();
                    int amount = 1;

                    if (t.get(i).type() == WORD) {
                        try {
                            amount = Integer.parseInt(t.get(i).value());
                            i++;
                        } catch (NumberFormatException ignored) { }
                    }

                    if (amount < 1 || amount > 64)
                        throw err(stmt, "Amount must be 1-64.");

                    statements.add(
                        new GiveItemStatement(item, amount, stmt.line())
                    );

                } else if (type.equals("clear")) {
                    statements.add(
                        new ClearInventoryStatement(stmt.line())
                    );

                } else {
                    throw err(stmt, "Unsupported statement: " + type);
                }

                if (t.get(i).type() != NEWLINE &&
                        t.get(i).type() != DEDENT &&
                        t.get(i).type() != EOF)
                    throw err(t.get(i), "Unexpected text.");

                i = skipLine(t, i);
            }

            if (t.get(i).type() == DEDENT) i++;
            if (t.get(i).type() == DEDENT) i++;

            if (statements.isEmpty())
                throw err(start, "Empty command.");

            commands.add(new ScriptCommand(name, statements, start.line()));
        }

        return new Script(path, List.copyOf(commands));
    }

    private static int skipLine(List<Lexer.Token> t, int i) {
        while (t.get(i).type() != NEWLINE &&
                t.get(i).type() != EOF) i++;

        if (t.get(i).type() == NEWLINE) i++;
        return i;
    }

    private static ScriptSyntaxException err(
            Lexer.Token t, String message) {
        return new ScriptSyntaxException(
            t.line(), t.column(), message
        );
    }
}
