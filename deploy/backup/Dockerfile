# syntax=docker/dockerfile:1

# Imagem do backup: o cliente do MySQL (mysqldump) com o script dentro.
# O script vai na imagem, e não montado como arquivo, porque o Coolify não leva os
# arquivos do repositório para o servidor como volume.
FROM mysql:8.4
COPY --chmod=755 backup.sh /usr/local/bin/backup.sh
ENTRYPOINT ["backup.sh"]
