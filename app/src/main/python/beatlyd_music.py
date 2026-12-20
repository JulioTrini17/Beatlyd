import json
from functools import lru_cache
from ytmusicapi import YTMusic


@lru_cache(maxsize=1)
def client():
    return YTMusic()


def search_images(query, kind):
    """Return public search thumbnails in the format consumed by Beatlyd."""
    results = []
    try:
        yt = client()
        entries = yt.search(query, filter="artists" if kind == "artist" else "albums", limit=8)
        for entry in entries:
            detail = entry
            try:
                if kind == "artist" and entry.get("browseId"):
                    detail = yt.get_artist(entry["browseId"])
                elif kind == "album" and entry.get("browseId"):
                    detail = yt.get_album(entry["browseId"])
            except Exception:
                pass
            images = detail.get("thumbnails") or entry.get("thumbnails") or []
            url = next((i.get("url") for i in sorted(images, key=lambda i: i.get("width", 0), reverse=True)
                        if i.get("url", "").startswith("https://")), None)
            if url:
                results.append({"name": entry.get("artist") or entry.get("title") or query, "url": url})
    except Exception:
        pass
    return json.dumps(results, ensure_ascii=False)
