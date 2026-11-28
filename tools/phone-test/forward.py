#!/usr/bin/env python3
"""Forward TCP connections to YAMCS, so Windows (and through it a phone) can reach it in WSL.

HTTP and WebSocket both pass through unchanged.
"""
import argparse
import asyncio


async def pipe(reader: asyncio.StreamReader, writer: asyncio.StreamWriter) -> None:
    try:
        while data := await reader.read(65536):
            writer.write(data)
            await writer.drain()
    except ConnectionError:
        pass
    finally:
        writer.close()


async def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--listen-host", default="0.0.0.0")
    parser.add_argument("--listen-port", type=int, default=18090)
    parser.add_argument("--target-host", default="127.0.0.1")
    parser.add_argument("--target-port", type=int, default=8090)
    args = parser.parse_args()

    async def handle(client_reader, client_writer) -> None:
        try:
            server_reader, server_writer = await asyncio.open_connection(
                args.target_host, args.target_port)
        except OSError as error:
            print(f"cannot reach {args.target_host}:{args.target_port}: {error}", flush=True)
            client_writer.close()
            return
        await asyncio.gather(
            pipe(client_reader, server_writer), pipe(server_reader, client_writer))

    server = await asyncio.start_server(handle, args.listen_host, args.listen_port)
    print(f"forwarding {args.listen_host}:{args.listen_port} -> "
          f"{args.target_host}:{args.target_port}", flush=True)
    async with server:
        await server.serve_forever()


if __name__ == "__main__":
    asyncio.run(main())
