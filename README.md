# AppTcc / Ludiko — aplicativo Android

Aplicativo educacional para crianças do **1º ao 5º ano do Ensino Fundamental**, com cadastro de responsável e criança, avatar, catálogo por ano escolar, jogos locais e integração com a API Ludiko.

O cadastro e a edição de perfil aceitam somente essas cinco séries. Perfis antigos fora dessa faixa mantêm seus dados e precisam ter a série atualizada pelo responsável para acessar os jogos. A API também deve receber a atualização correspondente para aplicar a regra em todos os clientes.

Este projeto reúne o estado atualizado do aplicativo, incluindo máscaras de cadastro, área do responsável, configurações, controle de reprodução dos jogos, avatar e categorias, página Início e a aba Jogos com mundos e carrosséis de aventuras.

## Abrir e compilar

Abra esta pasta no Android Studio. O SDK é configurado localmente pelo Android Studio; `local.properties` não é versionado.

Para gerar a versão conectada à API publicada, execute na raiz do projeto:

```powershell
./gradlew.bat assembleDebug '-PludikoApiUrl=https://apptcc-api.onrender.com' '-PludikoOnline=true'
```

O APK é gerado em `app/build/outputs/apk/debug/app-debug.apk`. A versão online exige uma origem HTTPS pública e desabilita conexões HTTP. A assinatura de distribuição é configurada separadamente; chaves e senhas não fazem parte do repositório.

O projeto requer JDK 21 para o Gradle, SDK Android 36 e as dependências declaradas nos arquivos Gradle. O JDK fornecido pelo Android Studio pode ser usado.

## Desenvolvimento local

A configuração padrão em `gradle.properties` usa `http://127.0.0.1:3000`. Para um aparelho conectado por ADB, encaminhe a porta com `adb reverse tcp:3000 tcp:3000`. Para o emulador sem encaminhamento, compile com `-PludikoApiUrl=http://10.0.2.2:3000`.

A API tem seu próprio repositório e precisa estar disponível para login, perfis, catálogo e gravação dos resultados. Credenciais do MongoDB e segredos da API não pertencem ao aplicativo.

## Jogos e testes

- Código Android: `app/src/main/java`.
- Jogos, imagens, fontes e sons incluídos no APK: `app/src/main/assets/jogos`.
- Catálogo dos jogos locais: `app/src/main/assets/jogos/games-manifest.json`.
- Testes unitários: `app/src/test`.
- Testes de interface, jogos, rede e áudio: `app/src/androidTest`.

Compilação e testes unitários:

```powershell
./gradlew.bat testDebugUnitTest assembleDebugAndroidTest '-PludikoApiUrl=https://apptcc-api.onrender.com' '-PludikoOnline=true'
```

Os testes instrumentados exigem emulador ou aparelho Android conectado. Os cenários que exibem dados demonstrativos usam perfis locais de teste.

Na validação da aba Jogos em 4 de outubro de 2026, sete testes de interface passaram no Samsung SM_A556E, incluindo carrossel, busca, filtros, avatar, cartões desabilitados e fonte ampliada para 150%. Os testes verificam a interface do catálogo e a seleção do jogo; essa execução não representa uma nova validação de todas as fases ou dos sons.

Os arquivos de atribuição dos sons permanecem junto aos recursos correspondentes, inclusive `app/src/main/assets/jogos/1ano/g3/audio/credits.json`.

## Área do responsável e histórico semanal

A área usa um PIN de quatro números. Na primeira configuração e na recuperação do PIN, o responsável confirma a senha da conta. A troca normal usa o PIN atual. O PIN fica protegido por hash no servidor; o app mantém apenas uma autorização temporária em memória. Ao sair da área, colocar o app em segundo plano ou após 15 minutos, é necessário entrar novamente. A API limita tentativas por conta.

O histórico é individual por criança, com semanas de segunda a domingo no horário de Brasília. É possível consultar semanas anteriores, tempo por dia, acertos/erros, pontos ganhos, atividades concluídas e desempenho por matéria. A comparação usa a semana anterior e identifica quando a semana atual ainda está em andamento. Partidas são contabilizadas após encerramento e sincronização, na data do registro no servidor.

O APK desta funcionalidade precisa da API atualizada com os endpoints de PIN e histórico semanal. Publicar a API antes de distribuir o novo aplicativo; versões anteriores precisarão atualizar para usar a área do responsável.
