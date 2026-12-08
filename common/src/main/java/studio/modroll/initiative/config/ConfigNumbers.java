package studio.modroll.initiative.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.util.GsonHelper;

final class ConfigNumbers {

    private ConfigNumbers() {}

    static double finiteDouble(JsonObject json, String key) {
        double value = GsonHelper.getAsDouble(json, key);
        if (!Double.isFinite(value)) {
            throw new JsonSyntaxException(key + " must be a finite number but was " + value);
        }
        return value;
    }
}
