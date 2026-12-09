# 機械の稼働条件

構造定義に条件を書いて、レシピに関係なく機械そのものを止める仕組みです。
ここでは条件の書き方と、稼働中に条件が崩れたときの扱いを説明します。

## 関連ドキュメント

- [DIY Multiblock! ドキュメント](./INDEX.md)
- [構造体の JSON フォーマット](../structures/JSON_FORMAT.md)
- [式のリファレンス](../recipes/EXPRESSION_REFERENCE.md)

---

## 1. 書き方

条件は構造定義のトップレベルに書きます。

```json
{
  "name": "rain_collector",
  "conditions": [
    { "weather": "RAIN" }
  ],
  "layers": [ "..." ]
}
```

条件が 1 つだけなら、配列にしなくても構いません。

```json
"conditions": { "weather": "RAIN" }
```

書ける条件はレシピの `conditions` と同じです（天候・バイオーム・ディメンション・ブロック・式・論理演算子）。
詳しくは [レシピの条件](../recipes/CONDITIONS.md) を参照してください。

### 機械の状態も条件にできる

式を使うと、機械自身の状態を見られます。

```json
"conditions": [
  { "expression": "energy > 1000" }
]
```

使える名前は [式のリファレンス](../recipes/EXPRESSION_REFERENCE.md) を参照してください。

> [!IMPORTANT]
> 複数の条件は **AND で結ばれます**。1 つでも満たさなければ機械は止まります。
> 「どれか 1 つでよい」なら `or` で明示的に囲んでください。
>
> ```json
> "conditions": [ { "or": [ { "weather": "RAIN" }, { "weather": "THUNDER" } ] } ]
> ```

## 2. 稼働中に条件が崩れたとき（`conditionPolicy`）

レシピの実行中に条件が崩れたときの扱いは、`conditionPolicy` で選べます。

| 値 | 挙動 |
|---|---|
| `pause`（既定） | 条件が戻れば続きから再開する。消費済みの材料は失われない |
| `abort` | レシピを破棄する。**消費済みの材料は戻らない** |

```json
{
  "conditions": [ { "weather": "RAIN" } ],
  "conditionPolicy": "abort"
}
```

## 3. Tips

読めない条件があると、`/diymultiblock reload` を実行したときにチャットへ件数が出て、`structures/errors.txt` とエディタのエラー一覧に構造の名前つきで載ります。その条件だけを落として、構造は登録されます（読めた条件だけで動きます）。

**読めない条件は、常に偽の条件としては残らず、捨てられます。** 条件の綴りを間違えると、書いたより少ない条件で機械が動くことになります。ログの "Dropping a machine condition" を確認してください。`conditionPolicy` に未知の値を書くと、警告を出して `pause` になります。

### 条件文はクライアントの言語で出る

GUI に出る条件の文は、サーバーから lang のキーと値の形で送られ、各クライアントが自分の言語に訳します。
条件には自分で `"description"` を書けます。`@` で始めると、`config/diymultiblock/lang/` に置いた lang ファイルのキーとして訳されます。
書き方は [英語版の Recipe Conditions §5](../../en/recipes/CONDITIONS.md#5-the-text-a-player-sees) を参照してください（日本語版はリリース時に追います）。
