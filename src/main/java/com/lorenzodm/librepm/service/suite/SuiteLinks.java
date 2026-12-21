package com.lorenzodm.librepm.service.suite;

import com.lorenzodm.librepm.core.entity.SuiteLink;
import com.lorenzodm.librepm.repository.SuiteLinkRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.regex.Pattern;

/** The cache of the other app's references, filled by its events and by the adoption; one row per reference. */
@Service
public class SuiteLinks {

    static final Pattern TYPE = Pattern.compile("^[a-z0-9_.]{1,64}$");

    private final SuiteLinkRepository links;

    public SuiteLinks(SuiteLinkRepository links) {
        this.links = links;
    }

    /**
     * Keeps a reference of {@code app} with its current code, label and state; a link to an app other than the sender
     * is dropped. False, and nothing kept, for a malformed type or id.
     */
    public boolean remember(String app, String type, String id, String code, String label, String state, String url) {
        if (type == null || !TYPE.matcher(type).matches() || id == null || id.isEmpty() || id.length() > 191) return false;
        SuiteLink link = links.findByAppAndRefTypeAndRefId(app, type, id).orElseGet(SuiteLink::new);
        link.setApp(app);
        link.setRefType(type);
        link.setRefId(id);
        link.setCode(limit(code, 191));
        link.setLabel(limit(label == null ? "" : label, 500));
        link.setState(limit(state == null ? "" : state, 64));
        link.setUrl(url != null && url.startsWith(app + "://") ? limit(url, 500) : null);
        link.setUpdatedAt(Instant.now());
        links.save(link);
        return true;
    }

    private static String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
