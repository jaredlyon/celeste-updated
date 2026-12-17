package dev.jaredalyon.celeste.fabric;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.arguments.StringArgument;

/** Command argument types; 26.4 rejects raw brigadier types at startup ("Invalid argument type"). */
final class Args {
    static ArgumentType<String> word() {
        return StringArgument.word();
    }
}
