# Motorcycle airflow and exposure

The planner keeps ambient temperature, provider apparent temperature and estimated airflow separate. It does not calculate a motorcycle-specific wind chill temperature.

With riding speed v, ambient wind speed w, and the angle θ between heading and the meteorological wind-from direction, the open-air relative speed is hypot(v + w cos θ, w sin θ). The crosswind magnitude is abs(w sin θ). Unknown direction or heading yields the range abs(v − w) to v + w. Each available hour is evaluated separately. Missing wind produces no projected range when all samples are missing. A gust advisory remains separate from the mean-wind calculation.

At 100 km/h, a 20 km/h headwind gives 120 km/h relative airflow and the same tailwind gives 80 km/h. A perpendicular 20 km/h wind gives about 102 km/h and a 20 km/h crosswind component. These are vector mechanics test cases. Forecast errors, road orientation, buildings, gear and rider position affect exposure. Windshield and fairing choices are recorded without guessed reduction factors.

Thermal, rain and equipment labels use cautious threshold rules. Wet layers, gusts, duration, humidity and protective clothing affect how people experience conditions, but reliable numerical heat transfer would require measurement and equipment-specific inputs. The NWS wind chill index has specific operating limits and skin-exposure assumptions. WearCast leaves the index out of motorcycling estimation. [NWS wind chill](https://www.weather.gov/safety/cold-wind-chill-chart).
