package net.vortexdevelopment.ultimatestacker.loot;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LootFunction {
    private String type;
    private Map<String, Object> properties = new HashMap<>();

    public LootFunction(String type) {
        this.type = type;
    }
}
