package com.example.resourceservice.service;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.mp3.Mp3Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

@Component
public class MetadataExtractor {

    public Map<String, Object> extractMetadata(byte[] mp3Data) {
        var metadata = new HashMap<String, Object>();

        try (var inputStream = new ByteArrayInputStream(mp3Data)) {
            var parser = new Mp3Parser();
            var handler = new BodyContentHandler();
            var tikaMetadata = new Metadata();
            var parseContext = new ParseContext();

            parser.parse(inputStream, handler, tikaMetadata, parseContext);

            var duration = tikaMetadata.get("xmpDM:duration");
            if (duration != null) {
                try {
                    var seconds = Double.parseDouble(duration);
                    var totalSeconds = (int) seconds;
                    var minutes = Math.min(totalSeconds / 60, 59);
                    var secs = totalSeconds % 60;
                    metadata.put("duration", String.format("%02d:%02d", minutes, secs));
                } catch (NumberFormatException e) {
                    metadata.put("duration", "00:00");
                }
            } else {
                metadata.put("duration", "00:00");
            }

            metadata.put("name", getMetadataValue(tikaMetadata, "dc:title", "title"));
            metadata.put("artist", getMetadataValue(tikaMetadata, "xmpDM:artist", "author"));
            metadata.put("album", getMetadataValue(tikaMetadata, "xmpDM:album", "album"));
            metadata.put("year", getYearValue(tikaMetadata));

        } catch (Exception e) {
            metadata.put("name", "Unknown");
            metadata.put("artist", "Unknown");
            metadata.put("album", "Unknown");
            metadata.put("duration", "00:00");
            metadata.put("year", "1900");
        }

        return metadata;
    }

    private String getMetadataValue(Metadata metadata, String... keys) {
        for (var key : keys) {
            var value = metadata.get(key);
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "Unknown";
    }

    private String getYearValue(Metadata metadata) {
        var yearKeys = new String[]{"xmpDM:releaseDate", "date"};
        for (var key : yearKeys) {
            var value = metadata.get(key);
            if (value != null && !value.trim().isEmpty()) {
                var year = value.trim();
                if (year.length() >= 4) {
                    var yearPart = year.substring(0, 4);
                    if (yearPart.matches("^(19|20)[0-9]{2}$")) {
                        return yearPart;
                    }
                }
            }
        }
        return "1900";
    }
}
