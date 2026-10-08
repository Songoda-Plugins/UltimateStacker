package net.vortexdevelopment.ultimatestacker.loot;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LootCondition {
    private String type;
    private Map<String, Object> properties = new HashMap<>();

    public LootCondition(String type) {
        this.type = type;
    }
}
