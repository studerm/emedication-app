package com.cistec.emed.ui.util;

import io.quarkus.qute.TemplateExtension;

@TemplateExtension(namespace = "enums")
public class EnumExtension {

    static String i18nKey(Enum<?> value) {
        return value.getDeclaringClass().getSimpleName() + "." + value.name();
    }
}
