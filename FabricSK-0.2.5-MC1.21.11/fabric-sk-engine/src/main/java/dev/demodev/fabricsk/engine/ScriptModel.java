
package dev.demodev.fabricsk.engine;

import java.nio.file.Path;
import java.util.List;

public final class ScriptModel {
    private ScriptModel() { }

    public record Script(Path path, List<ScriptCommand> commands) { }

    public record ScriptCommand(
        String name,
        List<Statement> statements,
        int line
    ) { }

    public sealed interface Statement permits
        SendStatement,
        GiveItemStatement,
        ClearInventoryStatement {
        int line();
    }

    public record SendStatement(
        String message,
        boolean toPlayer,
        int line
    ) implements Statement { }

    public record GiveItemStatement(
        String item,
        int amount,
        int line
    ) implements Statement { }

    public record ClearInventoryStatement(
        int line
    ) implements Statement { }
}
