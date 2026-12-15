# GoRest v3 API Testing

I built three independent Postman collections to test users, posts and comments in [GoRest v3](https://gorest.co.in/public/v3/users). Each collection creates its own test data, checks the API responses with JavaScript assertions and removes the records it created.

**Gorazd Ivanoski** · Software Testing coursework at FINKI · Postman, JavaScript, Newman

## Newman results

On 14 December 2026, I ran each collection twice with a 200 ms delay between requests. The three collections contain 55 request definitions. The table counts executions across both iterations.

| Collection | Requests executed | Assertions passed | Failures | Mean response time |
| --- | ---: | ---: | ---: | ---: |
| Users | 36 | 144 | 0 | 239 ms |
| Posts | 34 | 72 | 0 | 232 ms |
| Comments | 40 | 80 | 0 | 252 ms |
| **Total** | **110** | **296** | **0** | |

## What the tests check

| Operation | Expected behavior |
| --- | --- |
| Create | Valid data returns 201. Missing or invalid fields return 422. A duplicate user email returns 409. |
| Read | A public list and a newly created record return 200. A missing ID returns 404. |
| Update | A valid PATCH returns 200. An invalid value returns 422. |
| Delete | DELETE returns 204. A follow-up GET returns 404. Deleting the same user again also returns 404. |
| Access rules | POST with a missing or invalid token returns 401. Updating a read-only sample record returns 403. |

A successful response alone does not show whether a change persisted. After a write, the collection reads the resource again to check its stored state. After deletion, it checks that the same ID can no longer be retrieved.

## Repeatable test data

- Generate unique email addresses with `{{$guid}}` and pass IDs between requests using collection variables.
- Create the parent records needed for Posts and Comments in their own setup folders. Each collection can run independently.
- Delete dependent records first and limit cleanup to IDs created during the run.

## Run in Postman

1. Import `Users.postman_collection.json`, `Posts.postman_collection.json`, `Comments.postman_collection.json` and `GoRest.postman_environment.json`.
2. Select the GoRest environment. Keep `baseUrl` set to `https://gorest.co.in/public/v3` and `invalidToken` set to a dummy value.
3. Set the local value of `token` to your own GoRest token with read and write access to users, posts and comments. Keep the saved template blank and private values out of Git.
4. Run each complete collection with two iterations and a 200 ms delay. These tests create, update and delete test records on the live demo API.

## Run in Newman on Windows

Install Node.js and [Newman](https://learning.postman.com/docs/reference/newman-cli/command-line-integration-with-newman/). Use Postman Collection v2.1 JSON exports. Create a private copy of the environment file outside the repository, for example in your Windows home folder as `GoRest.local.json`. Set the value of `token` in that copy only. From this project directory, run the following commands in PowerShell.

```powershell
$envFile = Join-Path $HOME 'GoRest.local.json'
foreach ($name in 'Users', 'Posts', 'Comments') {
    newman run "$name.postman_collection.json" -e $envFile -n 2 --delay-request 200
    if ($LASTEXITCODE -ne 0) { throw "$name collection failed." }
}
```

Keep the private copy out of uploads and delete it when you finish testing.
