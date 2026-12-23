package com.cistec.emed.ui.util;

import com.google.common.base.Strings;
import io.quarkiverse.renarde.util.I18N;
import io.quarkus.arc.Arc;
import io.quarkus.qute.TemplateExtension;

import java.time.LocalDate;

@TemplateExtension(namespace = "msg")
public class MessageHelper {

    public static String periodText(LocalDate start, LocalDate end) {
        I18N i18n = Arc.container().instance(I18N.class).get();
        if (start != null && end != null) {
            return i18n.formatMessage("period.startToEnd", start, end);
        } else if (start != null) {
            return i18n.formatMessage("period.startOnly", start);
        } else if (end != null) {
            return i18n.formatMessage("period.endOnly", end);
        }
        return i18n.getMessage("period.undefined");
    }

    public static String routeAndPatientText(String route, String patientInstruction) {
        StringBuilder text = new StringBuilder();
        if (!Strings.isNullOrEmpty(route)) {
            I18N i18n = Arc.container().instance(I18N.class).get();
            text.append(i18n.getMessage(route));
        }
        if (!Strings.isNullOrEmpty(patientInstruction)) {
            if (!text.isEmpty()) {
                text.append(" / ");
            }
            text.append(patientInstruction);
        }
        return text.toString();
    }

}
