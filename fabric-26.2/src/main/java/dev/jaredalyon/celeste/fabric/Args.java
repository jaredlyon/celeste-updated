package dev.jaredalyon.celeste.fabric;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

/** Command argument types; 26.4 moved them behind net.minecraft.commands.arguments.StringArgument. */
final class Args {
    static ArgumentType<String> word() {
        return StringArgumentType.word();
    }
}
