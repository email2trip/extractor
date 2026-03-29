document.addEventListener("DOMContentLoaded", () => {
    const filtersContainer = document.getElementById("trip-year-filters");
    const tripList = document.getElementById("trip-list");

    if (!filtersContainer || !tripList) {
        return;
    }

    const tripCards = Array.from(tripList.querySelectorAll("[data-start-year]"));
    if (tripCards.length === 0) {
        return;
    }

    const years = Array.from(
        new Set(
            tripCards
                .map((card) => card.dataset.startYear?.trim())
                .filter((year) => year)
        )
    ).sort((left, right) => Number(right) - Number(left));

    const renderSelection = (selectedYear) => {
        for (const button of filtersContainer.querySelectorAll("[data-filter-year]")) {
            const isSelected = button.dataset.filterYear === selectedYear;
            button.classList.toggle("btn-primary", isSelected);
            button.classList.toggle("btn-outline-secondary", !isSelected);
            button.setAttribute("aria-pressed", String(isSelected));
        }

        for (const card of tripCards) {
            card.hidden = selectedYear !== "ALL" && card.dataset.startYear !== selectedYear;
        }
    };

    const createFilterButton = (label, value) => {
        const button = document.createElement("button");
        button.type = "button";
        button.dataset.filterYear = value;
        button.className = value === "ALL" ? "btn btn-primary" : "btn btn-outline-secondary";
        button.textContent = label;
        button.setAttribute("aria-pressed", String(value === "ALL"));
        button.addEventListener("click", () => renderSelection(value));
        return button;
    };

    filtersContainer.appendChild(createFilterButton("All", "ALL"));
    for (const year of years) {
        filtersContainer.appendChild(createFilterButton(year, year));
    }

    const imageUrlCache = new Map();

    const fetchImageUrlForTitle = async (title) => {
        const url = new URL("https://en.wikipedia.org/w/api.php");
        url.searchParams.set("action", "query");
        url.searchParams.set("format", "json");
        url.searchParams.set("origin", "*");
        url.searchParams.set("redirects", "1");
        url.searchParams.set("prop", "pageimages");
        url.searchParams.set("piprop", "thumbnail");
        url.searchParams.set("pithumbsize", "640");
        url.searchParams.set("titles", title);

        const response = await fetch(url);
        if (!response.ok) {
            return null;
        }

        const payload = await response.json();
        const pages = payload?.query?.pages ?? {};
        for (const page of Object.values(pages)) {
            const source = page?.thumbnail?.source;
            if (source) {
                return source;
            }
        }
        return null;
    };

    const findDestinationImageUrl = async (city, country) => {
        if (!city) {
            return null;
        }

        const cacheKey = `${city}|${country ?? ""}`.toLowerCase();
        if (imageUrlCache.has(cacheKey)) {
            return imageUrlCache.get(cacheKey);
        }

        const candidates = country
            ? [`${city}, ${country}`, `${city} (${country})`, city]
            : [city];

        const imagePromise = (async () => {
            for (const title of candidates) {
                const imageUrl = await fetchImageUrlForTitle(title);
                if (imageUrl) {
                    return imageUrl;
                }
            }
            return null;
        })();

        imageUrlCache.set(cacheKey, imagePromise);
        return imagePromise;
    };

    const loadTripCardImage = async (card) => {
        const city = card.dataset.city?.trim();
        const country = card.dataset.country?.trim();
        const image = card.querySelector(".trip-list-image");
        const placeholder = card.querySelector(".trip-list-placeholder");

        if (!city || !image || !placeholder) {
            return;
        }

        try {
            const imageUrl = await findDestinationImageUrl(city, country);
            if (!imageUrl) {
                return;
            }
            image.src = imageUrl;
            image.classList.remove("d-none");
            placeholder.classList.add("d-none");
        } catch (error) {
            console.debug("Failed to load Wikimedia image", { city, country, error });
        }
    };

    for (const card of tripCards) {
        void loadTripCardImage(card);
    }
});
