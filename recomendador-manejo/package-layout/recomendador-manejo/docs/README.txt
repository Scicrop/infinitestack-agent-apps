Recomendador de Manejo — InfiniteStack Agent App
================================================

Modelos Random Forest e Gradient Boosted Trees (XGBoost) para prever
produtividade de cana-de-açúcar (QT_TCH_REAL) com base em dados históricos
de gold.sugarcane_productivity.

Instalação:
  plugininstall -path recomendador-manejo-1.2.0.ispz

Fonte de dados:
  PostgreSQL: gold.sugarcane_productivity
  Oracle:     <USUARIO>.GOLD_SUGARCANE_PRODUCTIVITY
              (no Oracle a camada gold é prefixo no schema do usuário do destino)

Bancos suportados: postgres e oracle (escolhido pelo IS_DESTINATION_DB do host)
