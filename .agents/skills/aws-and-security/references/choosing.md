# When to prefer which approach

What AWS's own guides say, read on 2027-01-01: no opinion formed here. A decision starts from them and does not end
there. AWS sells what it recommends, and only about compute does a source that doesn't sell it say the same. Guides
change too: read the one you need again, and work out what each option costs (`SKILL.md`), before you propose one.

[The guides][guides] say when they last changed, nearly all of them. For what they don't cover, use
`search_documentation` with the topic `general`. AWS renames its pages: where a link no longer works,
`toc-contents.json` in the same folder of the site lists the pages of that guide.

## How to weigh the options

- Start from what the application must do: how long it may be away, what data it may lose, how fast it must answer. Pay
  for redundancy where being away would cost more than the redundancy ([cost][], [reliability][]).
- Compare the whole cost, with the work to patch, scale and run each option and the data it transfers. The listed price
  alone misleads ([COST05][]).
- Managed and serverless services leave no idle capacity to pay for. They fit unless they miss what the part must do,
  such as how fast it answers ([COST05-BP05][]).
- Pay on demand for what is short or hard to forecast. Commit to a year or more only for the floor of a steady use, not
  its peak. Stop what is not production while nobody uses it ([COST07-BP01][]).
- A security requirement is not traded away: meet it at the lowest cost. Weigh a control by how likely the threat is and
  how much it would hurt ([security][]).
- Write down the options, what they cost, why one won, how to see that it works, and when to decide again
  ([security][]).

## Which service

- **Compute** ([Lambda or Fargate][]). Lambda for events, traffic that nobody can forecast, and runs of up to 15
  minutes. Fargate for what runs without a stop, keeps connections open or needs resources of its own. Under steady,
  high traffic all day, containers usually cost less ([AWS][finops]; also [Mike Roberts][roberts], in 2018).
- **Database.** Here AWS's pages don't agree. [Its guide][databases] starts a new application on Aurora DSQL, on Aurora
  PostgreSQL if it needs extensions, procedural languages or triggers, or on DynamoDB if it only looks things up by key.
  [Its comparison][aurora-rds], partly written by AI, starts on RDS when the load is small or you are unsure, as moving
  to Aurora later is easy.
  - Aurora Serverless v2 for a load that varies a lot, and for [development and tests][serverless-v2], where it can
    stop. Not here: a stopped one takes [15 seconds to start, and 30 or more after a day][auto-pause], and the owner
    does not accept that wait. With a minimum capacity above 0 it never stops.
  - DSQL does not wait for a lock: a conflict fails at the commit, and the application must try again. This one waits
    for locks (`*ForUpdate`, `*ForShare`).
  - A second zone (Multi-AZ) can double the cost: weigh it against the harm while the database is away ([cost][]).
- **Cache** ([serverless or nodes][cache]). Serverless for most, above all for a new cache, many small ones, or traffic
  that nobody can forecast. Nodes when the traffic is predictable, when it keeps most of their memory full, or for what
  only they have: durability, a copy in another Region, reserved nodes.
- **In front of a function.** [An HTTP API][http-rest] costs less. A REST API when you need API keys, limits for each
  client, validation of requests, AWS WAF or a private API. [A function URL][function-url] for something simple or a
  prototype: it knows only IAM or nobody.
- **The way out of the network.** A NAT gateway rather than [a NAT instance][nat]: more available and less work. Less
  traffic through it: endpoints for S3 and DynamoDB cost nothing, those for other services are billed by the hour and
  by the gigabyte, and [usually cost less][endpoints] when the gateway is there only to reach AWS. Over IPv6, the
  [egress-only gateway][egress-only] has no charge of its own.
- **Messages** ([SQS, SNS or EventBridge][messages]). SQS for work that waits until somebody takes it. SNS for one
  message to many at once. EventBridge for events from many sources, sent on by what they contain, in no order.
- **In front of a public API** ([WAF or Shield][waf-shield], [WKLD.14][]). API Gateway stops floods of packets at no
  charge. AWS WAF, which is billed, filters requests: injection, too many from one address.

## What comes first in security

- **On AWS, with few people:** the [Startup Security Baseline][baseline]. Its 32 controls were chosen to remove the most
  common risks with little work: 17 for the account (the root user, MFA, roles in place of keys, CloudTrail, a budget,
  IAM Access Analyzer, GuardDuty, Security Hub...) and 15 for what runs in it. Later, the
  [Security Reference Architecture][sra].
- **In a repository:** [OpenSSF Scorecard][scorecard] gives each of its checks a risk. Critical: dangerous workflows,
  and webhooks without a secret. High, among others: what the tokens may do, protected branches, reviews, known
  vulnerabilities, signed releases. Medium, among others: static analysis, fuzzing, pinned dependencies.

[guides]: https://docs.aws.amazon.com/decision-guides/
[cost]: https://docs.aws.amazon.com/wellarchitected/latest/framework/cost-understanding-tradeoffs.html
[reliability]: https://docs.aws.amazon.com/wellarchitected/latest/framework/rel-understanding-tradeoffs.html
[security]: https://docs.aws.amazon.com/wellarchitected/latest/framework/sec-understanding-tradeoffs.html
[COST05]: https://docs.aws.amazon.com/wellarchitected/latest/framework/cost05.html
[COST05-BP05]: https://docs.aws.amazon.com/wellarchitected/latest/framework/cost05-bp05.html
[COST07-BP01]: https://docs.aws.amazon.com/wellarchitected/latest/framework/cost07-bp01.html
[Lambda or Fargate]: https://docs.aws.amazon.com/decision-guides/latest/decision-guides/fargate-or-lambda.html
[finops]: https://aws.amazon.com/blogs/aws-cloud-financial-management/a-finops-guide-to-comparing-containers-and-serverless-functions-for-compute/
[roberts]: https://martinfowler.com/articles/serverless.html
[databases]: https://docs.aws.amazon.com/decision-guides/latest/decision-guides/databases-on-aws-how-to-choose.html
[aurora-rds]: https://aws.amazon.com/compare/aurora-and-rds/
[serverless-v2]: https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/aurora-serverless-v2.html
[auto-pause]: https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/aurora-serverless-v2-auto-pause.html
[cache]: https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/WhatIs.deployment.html
[http-rest]: https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-vs-rest.html
[function-url]: https://docs.aws.amazon.com/lambda/latest/dg/furls-http-invoke-decision.html
[nat]: https://docs.aws.amazon.com/vpc/latest/userguide/vpc-nat-comparison.html
[endpoints]: https://docs.aws.amazon.com/wellarchitected/latest/serverless-applications-lens/leverage-vpc-endpoints.html
[egress-only]: https://docs.aws.amazon.com/vpc/latest/userguide/egress-only-internet-gateway.html
[messages]: https://docs.aws.amazon.com/decision-guides/latest/decision-guides/sns-or-sqs-or-eventbridge.html
[waf-shield]: https://docs.aws.amazon.com/decision-guides/latest/decision-guides/waf-or-shield.html
[WKLD.14]: https://docs.aws.amazon.com/prescriptive-guidance/latest/aws-startup-security-baseline/wkld-14.html
[baseline]: https://docs.aws.amazon.com/prescriptive-guidance/latest/aws-startup-security-baseline/welcome.html
[sra]: https://docs.aws.amazon.com/prescriptive-guidance/latest/security-reference-architecture/welcome.html
[scorecard]: https://raw.githubusercontent.com/ossf/scorecard/main/docs/checks.md
