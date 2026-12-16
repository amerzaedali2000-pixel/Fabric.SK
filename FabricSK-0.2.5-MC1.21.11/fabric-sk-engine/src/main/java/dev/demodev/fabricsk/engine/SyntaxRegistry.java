package dev.demodev.fabricsk.engine;

import dev.demodev.fabricsk.engine.ScriptModel.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SyntaxRegistry {

    @FunctionalInterface
    public interface EffectHandler<T> {
        void execute(T statement, ExecutionContext context);
    }

    private final Map<Class<?>, EffectHandler<?>> handlers = new LinkedHashMap<>();

    public SyntaxRegistry() {

        register(SendStatement.class, (s, c) -> {
            String text = Expression.interpolate(s.message(), c);

            if (s.toPlayer() && c.player() != null)
                c.player().sendSystemMessage(Component.literal(text));
            else
                c.source().sendSuccess(() -> Component.literal(text), false);
        });

        register(GiveItemStatement.class, (s, c) -> {
            if (c.player() == null) {
                c.source().sendFailure(Component.literal("This command requires a player."));
                return;
            }

            try {
                ResourceLocation id = ResourceLocation.parse(s.item());

                var item = BuiltInRegistries.ITEM.getOptional(id);

                if (item.isEmpty()) {
                    c.source().sendFailure(Component.literal("Unknown item: " + s.item()));
                    return;
                }

                c.player().getInventory().add(new ItemStack(item.get(), s.amount()));
                c.player().sendSystemMessage(Component.literal("Item received!"));

            } catch (Exception e) {
                c.source().sendFailure(Component.literal("Invalid item: " + s.item()));
            }
        });

        register(ClearInventoryStatement.class, (s, c) -> {
            if (c.player() == null) {
                c.source().sendFailure(Component.literal("This command requires a player."));
                return;
            }

            c.player().getInventory().clearContent();
            c.player().sendSystemMessage(Component.literal("Inventory cleared!"));
        });
    }

    public <T> void register(Class<T> type, EffectHandler<T> handler) {
        handlers.put(type, handler);
    }

    @SuppressWarnings("unchecked")
    public void execute(Object statement, ExecutionContext context) {
        EffectHandler<Object> handler =
            (EffectHandler<Object>) handlers.get(statement.getClass());

        if (handler == null)
            throw new IllegalArgumentException(
                "No syntax handler registered for " +
                statement.getClass().getSimpleName()
            );

        handler.execute(statement, context);
    }

    public int size() {
        return handlers.size();
    }
}
