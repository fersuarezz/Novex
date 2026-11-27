package giis.ips.service.audit;

import giis.ips.domain.model.user.UserDto;
import jakarta.annotation.Nullable;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Las personas del club en un momento dado, para cambiar sus nombres por su seudónimo: el de un dato que es un nombre
 * y los que aparezcan dentro de un texto libre (un comentario). Solo se buscan nombres completos (nombre y apellidos):
 * un nombre de pila suelto daría demasiados falsos positivos.
 */
public final class PeopleDirectory {

    private final Pseudonymizer pseudonymizer;
    /** Nombre normalizado → seudónimo. Un nombre que comparten varios lleva el seudónimo del nombre, no de nadie. */
    private final Map<String, String> byName = new HashMap<>();
    @Nullable
    private final Pattern names;

    PeopleDirectory(Pseudonymizer pseudonymizer, Collection<UserDto> people) {
        this.pseudonymizer = pseudonymizer;
        Map<String, List<UserDto>> grouped = people.stream()
                .filter(user -> user.name() != null && user.surname() != null)
                .collect(Collectors.groupingBy(user -> normalize(fullName(user))));
        grouped.forEach((name, users) -> byName.put(name, users.stream().map(UserDto::id).distinct().count() == 1
                ? pseudonymizer.of(users.get(0).id())
                : pseudonymizer.ofUnknownName(name)));

        // Los más largos primero, para que "Ana Ruiz Gil" gane a "Ana Ruiz"
        List<String> fullNames = people.stream()
                .filter(user -> user.name() != null && user.surname() != null)
                .map(PeopleDirectory::fullName)
                .map(name -> name.trim().replaceAll("\\s+", " "))
                .filter(name -> name.contains(" "))
                .distinct()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();
        this.names = fullNames.isEmpty() ? null : Pattern.compile(
                "(?<![\\p{L}\\p{N}])(" + fullNames.stream()
                        .map(name -> Pattern.quote(name).replace(" ", "\\E\\s+\\Q"))
                        .collect(Collectors.joining("|")) + ")(?![\\p{L}\\p{N}])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    /** El seudónimo de un usuario. */
    public String of(long userId) {
        return pseudonymizer.of(userId);
    }

    /** El seudónimo de quien se llama así; si no es nadie conocido, uno estable sacado del propio nombre. */
    public String ofName(String name) {
        String normalized = normalize(name);
        return Objects.requireNonNullElseGet(byName.get(normalized), () -> pseudonymizer.ofUnknownName(normalized));
    }

    /** El texto con el nombre completo de cada persona conocida cambiado por su seudónimo. */
    @Nullable
    public String replaceNames(@Nullable String text) {
        if (text == null || text.isEmpty() || names == null) {
            return text;
        }
        Matcher matcher = names.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(out, Matcher.quoteReplacement(ofName(matcher.group(1))));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String fullName(UserDto user) {
        return user.name() + " " + user.surname();
    }

    /** Sin mayúsculas, tildes ni espacios de más: "José  Pérez" y "jose perez" son el mismo nombre. */
    static String normalize(String name) {
        String withoutAccents = Normalizer.normalize(name.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
