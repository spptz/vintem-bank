# A "porta de saída" da API para a internet: um proxy que só deixa passar para os serviços de push.
# A API mora numa rede sem internet; se um dia for invadida, daqui ela não fala com mais ninguém.
FROM alpine:3.21
RUN apk add --no-cache tinyproxy
COPY tinyproxy.conf permitidos /etc/tinyproxy/
LABEL org.opencontainers.image.source=https://github.com/spptz/vintem-bank
USER tinyproxy
EXPOSE 8888
# -d: fica em primeiro plano, como um container espera, e escreve o log na saída padrão.
CMD ["tinyproxy", "-d", "-c", "/etc/tinyproxy/tinyproxy.conf"]
