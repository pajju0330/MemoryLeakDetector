package org.leakdetector.core;

import java.util.Map;

public class LeakKey {
    private final String typeName;
    private final String label;
    private final Map<String, String> context;

    public LeakKey(String typeName, String label, Map<String, String> context){
        this.typeName = typeName;
        this.label = label;
        this.context = context;
    }

    public static LeakKey of(Object obj, String label){
        return new LeakKey(obj.getClass().getName(), label, null);
    }

    public String getTypeName() {
        return typeName;
    }

    public String getLabel() {
        return label;
    }

    public Map<String, String> getContext() {
        return context;
    }
}
