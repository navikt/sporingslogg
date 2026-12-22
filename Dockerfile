FROM europe-north1-docker.pkg.dev/cgr-nav/pull-through/nav.no/jre:openjdk-25

ENV LANG="nb_NO.UTF-8" LC_ALL="nb_NO.UTF-8" TZ="Europe/Oslo"
ENV TZ=Europe/Oslo
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Europe/Oslo -XX:MaxRAMPercentage=75 -XX:ActiveProcessorCount=2 --add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.base/java.math=ALL-UNNAMED"

COPY build/libs/sporingslogg.jar /app/app.jar

CMD ["-jar", "/app/app.jar"]
